package com.piyushmangave.orderservice.services;

import java.math.BigDecimal;

import com.piyushmangave.orderservice.clients.KafkaProducerClient;
import com.piyushmangave.orderservice.dtos.inventory.InventoryReservationRequestDto;
import com.piyushmangave.orderservice.dtos.orders.CreateOrderItemDto;
import com.piyushmangave.orderservice.dtos.orders.CreateOrderRequestDto;
import com.piyushmangave.orderservice.dtos.orders.OrderEventDto;
import com.piyushmangave.orderservice.dtos.orders.ShippingAddressDto;
import com.piyushmangave.orderservice.dtos.payments.CreatePaymentLinkRequestDto;
import com.piyushmangave.orderservice.dtos.payments.CreatePaymentLinkResponseDto;
import com.piyushmangave.orderservice.dtos.products.GetProductResponseDto;
import com.piyushmangave.orderservice.exceptions.OrderNotFoundException;
import com.piyushmangave.orderservice.models.Order;
import com.piyushmangave.orderservice.models.OrderItem;
import com.piyushmangave.orderservice.models.OrderStatus;
import com.piyushmangave.orderservice.repositories.OrderRepository;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service("dbOrderService")
public class OrderServiceDBImpl implements OrderService {
    private final OrderRepository orderRepository;
    private final RestTemplate restTemplate;
    private final KafkaProducerClient kafkaProducerClient;
    private final ObjectMapper objectMapper;

    public OrderServiceDBImpl(
            OrderRepository orderRepository,
            RestTemplate restTemplate,
            KafkaProducerClient kafkaProducerClient,
            ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.restTemplate = restTemplate;
        this.kafkaProducerClient = kafkaProducerClient;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public Order createOrder(CreateOrderRequestDto requestDto, String authorizationHeader) {
        validateCreateOrderRequest(requestDto);

        Order order = new Order();
        order.setUserId(requestDto.getUserId());
        order.setUserEmail(requestDto.getUserEmail());
        order.setOrderStatus(OrderStatus.CREATED);
        order.setCreatedAt(new Date());
        order.setUpdatedAt(new Date());
        order.setIsDeleted(false);

        copyShippingAddress(order, requestDto.getShippingAddress());

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<CreateOrderItemDto> reservedItems = new ArrayList<>();

        for (CreateOrderItemDto createOrderItemDto : requestDto.getOrderItems()) {
            ResponseEntity<GetProductResponseDto> productResponseEntity = restTemplate.exchange(
                    "http://backendproject/products/{id}",
                    HttpMethod.GET,
                    createHttpEntity(authorizationHeader),
                    GetProductResponseDto.class,
                    createOrderItemDto.getProductId()
            );
            GetProductResponseDto productResponseDto = productResponseEntity.getBody();

            if (productResponseDto == null || productResponseDto.getProduct() == null) {
                throw new RuntimeException("Product not found with id: " + createOrderItemDto.getProductId());
            }

            if (createOrderItemDto.getQuantity() == null || createOrderItemDto.getQuantity() <= 0) {
                throw new RuntimeException("Quantity should be greater than zero");
            }

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(productResponseDto.getProduct().getId());
            orderItem.setProductName(productResponseDto.getProduct().getTitle());
            orderItem.setPriceAtPurchase(productResponseDto.getProduct().getPrice());
            orderItem.setQuantity(createOrderItemDto.getQuantity());
            orderItem.setCreatedAt(new Date());
            orderItem.setUpdatedAt(new Date());
            orderItem.setIsDeleted(false);
            orderItem.setOrder(order);

            order.getOrderItems().add(orderItem);

            totalAmount = totalAmount.add(orderItem.getPriceAtPurchase().multiply(BigDecimal.valueOf(orderItem.getQuantity())));
        }

        // Fail before reserving stock if the total cannot be represented in paise.
        totalAmount = totalAmount.setScale(2);
        if (totalAmount.signum() <= 0 || totalAmount.precision() > 18) {
            throw new IllegalArgumentException("Invalid order total");
        }
        try {
            for (CreateOrderItemDto createOrderItemDto : requestDto.getOrderItems()) {
                reserveInventory(createOrderItemDto, authorizationHeader);
                reservedItems.add(createOrderItemDto);
            }

            order.setTotalAmount(totalAmount);

            Order savedOrder = orderRepository.save(order);
            publishOrderEvent("order_created", savedOrder);

            CreatePaymentLinkRequestDto createPaymentLinkRequestDto = new CreatePaymentLinkRequestDto();
            createPaymentLinkRequestDto.setName(requestDto.getCustomerName());
            createPaymentLinkRequestDto.setOrderId(savedOrder.getId());
            createPaymentLinkRequestDto.setEmail(requestDto.getUserEmail());
            createPaymentLinkRequestDto.setAmount(savedOrder.getTotalAmount());

            try {
                CreatePaymentLinkResponseDto paymentLinkResponseDto = restTemplate.postForObject(
                        "http://paymentservice/payments",
                        createPaymentLinkRequestDto,
                        CreatePaymentLinkResponseDto.class
                );

                if (paymentLinkResponseDto != null && paymentLinkResponseDto.getUrl() != null
                        && !paymentLinkResponseDto.getUrl().isBlank()) {
                    savedOrder.setPaymentLink(paymentLinkResponseDto.getUrl());
                    savedOrder.setOrderStatus(OrderStatus.PAYMENT_PENDING);
                } else {
                    releaseReservedInventoryForCreateItems(requestDto.getOrderItems(), authorizationHeader);
                    savedOrder.setOrderStatus(OrderStatus.FAILED);
                }
            } catch (Exception exception) {
                System.err.println("=== PAYMENT SERVICE CALL FAILED ===");
                exception.printStackTrace();
                releaseReservedInventoryForCreateItems(requestDto.getOrderItems(), authorizationHeader);
                savedOrder.setOrderStatus(OrderStatus.FAILED);
            }

            savedOrder.setUpdatedAt(new Date());
            Order updatedOrder = orderRepository.save(savedOrder);
            publishOrderEvent("order_status_changed", updatedOrder);

            return updatedOrder;
        } catch (Exception exception) {
            if (!reservedItems.isEmpty()) {
                releaseReservedInventoryForCreateItems(reservedItems, authorizationHeader);
            }
            throw exception;
        }
    }

    @Override
    public Order getOrderById(Long id) throws OrderNotFoundException {
        Optional<Order> orderOptional = orderRepository.findById(id);
        if (orderOptional.isEmpty()) {
            throw new OrderNotFoundException();
        }

        return orderOptional.get();
    }

    @Override
    public List<Order> getOrdersByUserId(Long userId) {
        return orderRepository.findAllByUserId(userId);
    }

    @Override
    @Transactional
    public Order cancelOrder(Long id, String authorizationHeader) throws OrderNotFoundException {
        Order order = getOrderById(id);

        if (!order.getOrderStatus().equals(OrderStatus.CREATED) &&
                !order.getOrderStatus().equals(OrderStatus.PAYMENT_PENDING)) {
            throw new RuntimeException("Only created or payment pending orders can be cancelled");
        }

        releaseReservedInventoryForOrderItems(order.getOrderItems(), authorizationHeader);
        order.setOrderStatus(OrderStatus.CANCELLED);
        order.setUpdatedAt(new Date());

        Order savedOrder = orderRepository.save(order);
        publishOrderEvent("order_cancelled", savedOrder);
        return savedOrder;
    }

    @Override
    @Transactional
    public Order processPaymentSuccess(Long id, String authorizationHeader) throws OrderNotFoundException {
        Order order = getOrderById(id);

        if (order.getOrderStatus().equals(OrderStatus.CONFIRMED)) {
            System.out.println("Order #" + id + " is already CONFIRMED. Returning idempotently.");
            return order;
        }

        if (order.getOrderStatus().equals(OrderStatus.FAILED) || order.getOrderStatus().equals(OrderStatus.CANCELLED)) {
            throw new IllegalStateException("Cannot confirm order #" + id + " in status: " + order.getOrderStatus());
        }

        confirmReservedInventoryForOrderItems(order.getOrderItems(), authorizationHeader, id);
        order.setOrderStatus(OrderStatus.CONFIRMED);
        order.setUpdatedAt(new Date());

        Order savedOrder = orderRepository.save(order);
        publishOrderEvent("order_status_changed", savedOrder);
        return savedOrder;
    }

    @Override
    @Transactional
    public Order processPaymentFailure(Long id, String authorizationHeader) throws OrderNotFoundException {
        Order order = getOrderById(id);

        if (order.getOrderStatus().equals(OrderStatus.FAILED) || order.getOrderStatus().equals(OrderStatus.CANCELLED)) {
            System.out.println("Order #" + id + " is already FAILED. Returning idempotently.");
            return order;
        }

        if (order.getOrderStatus().equals(OrderStatus.CONFIRMED)) {
            throw new IllegalStateException("Cannot fail an already CONFIRMED order #" + id);
        }

        releaseReservedInventoryForOrderItems(order.getOrderItems(), authorizationHeader);
        order.setOrderStatus(OrderStatus.FAILED);
        order.setUpdatedAt(new Date());

        Order savedOrder = orderRepository.save(order);
        publishOrderEvent("order_status_changed", savedOrder);
        return savedOrder;
    }

    private void validateCreateOrderRequest(CreateOrderRequestDto requestDto) {
        if (requestDto.getUserId() == null) {
            throw new RuntimeException("User id is mandatory");
        }

        if (requestDto.getUserEmail() == null || requestDto.getUserEmail().isBlank()) {
            throw new RuntimeException("User email is mandatory");
        }

        if (requestDto.getCustomerName() == null || requestDto.getCustomerName().isBlank()) {
            throw new RuntimeException("Customer name is mandatory");
        }

        if (requestDto.getShippingAddress() == null) {
            throw new RuntimeException("Shipping address is mandatory");
        }

        if (requestDto.getOrderItems() == null || requestDto.getOrderItems().isEmpty()) {
            throw new RuntimeException("Order items are mandatory");
        }
    }

    private void copyShippingAddress(Order order, ShippingAddressDto shippingAddressDto) {
        order.setShippingFullName(shippingAddressDto.getFullName());
        order.setShippingPhoneNumber(shippingAddressDto.getPhoneNumber());
        order.setShippingAddressLine1(shippingAddressDto.getAddressLine1());
        order.setShippingAddressLine2(shippingAddressDto.getAddressLine2());
        order.setShippingCity(shippingAddressDto.getCity());
        order.setShippingState(shippingAddressDto.getState());
        order.setShippingPostalCode(shippingAddressDto.getPostalCode());
        order.setShippingCountry(shippingAddressDto.getCountry());
    }

    private void reserveInventory(CreateOrderItemDto createOrderItemDto, String authorizationHeader) {
        InventoryReservationRequestDto reservationRequestDto = new InventoryReservationRequestDto();
        reservationRequestDto.setProductId(createOrderItemDto.getProductId());
        reservationRequestDto.setQuantity(createOrderItemDto.getQuantity());

        Reservation response = restTemplate.postForObject(
                "http://inventoryService/inventory/reservations",
                createHttpEntity(reservationRequestDto, authorizationHeader),
                Reservation.class
        );
        if (response == null || !createOrderItemDto.getProductId().equals(response.productId())
                || response.availableQuantity() == null || response.availableQuantity() < 0
                || response.reservedQuantity() == null || response.reservedQuantity() < createOrderItemDto.getQuantity()) {
            throw new IllegalStateException("Inventory did not acknowledge the reservation");
        }
    }

    public record Reservation(Long productId, Integer availableQuantity, Integer reservedQuantity) {}

    private void releaseReservedInventoryForCreateItems(
            List<CreateOrderItemDto> reservedItems,
            String authorizationHeader) {
        for (CreateOrderItemDto reservedItem : reservedItems) {
            InventoryReservationRequestDto reservationRequestDto = new InventoryReservationRequestDto();
            reservationRequestDto.setProductId(reservedItem.getProductId());
            reservationRequestDto.setQuantity(reservedItem.getQuantity());

            restTemplate.postForObject(
                    "http://inventoryService/inventory/reservations/release",
                    createHttpEntity(reservationRequestDto, authorizationHeader),
                    String.class
            );
        }
    }

    private void releaseReservedInventoryForOrderItems(
            List<OrderItem> reservedItems,
            String authorizationHeader) {
        for (OrderItem reservedItem : reservedItems) {
            InventoryReservationRequestDto reservationRequestDto = new InventoryReservationRequestDto();
            reservationRequestDto.setProductId(reservedItem.getProductId());
            reservationRequestDto.setQuantity(reservedItem.getQuantity());

            restTemplate.postForObject(
                    "http://inventoryService/inventory/reservations/release",
                    createHttpEntity(reservationRequestDto, authorizationHeader),
                    String.class
            );
        }
    }

    private void confirmReservedInventoryForOrderItems(
            List<OrderItem> reservedItems,
            String authorizationHeader,
            Long orderId) {
        for (OrderItem reservedItem : reservedItems) {
            InventoryReservationRequestDto reservationRequestDto = new InventoryReservationRequestDto();
            reservationRequestDto.setProductId(reservedItem.getProductId());
            reservationRequestDto.setQuantity(reservedItem.getQuantity());

            restTemplate.postForObject(
                    "http://inventoryService/inventory/reservations/confirm?orderId=" + orderId,
                    createHttpEntity(reservationRequestDto, authorizationHeader),
                    String.class
            );
        }
    }

    private HttpEntity<String> createHttpEntity(String authorizationHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        return new HttpEntity<>(headers);
    }

    private HttpEntity<Object> createHttpEntity(Object body, String authorizationHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        return new HttpEntity<>(body, headers);
    }

    private void publishOrderEvent(String topic, Order order) {
        try {
            OrderEventDto orderEventDto = new OrderEventDto();
            orderEventDto.setOrderId(order.getId());
            orderEventDto.setUserId(order.getUserId());
            orderEventDto.setUserEmail(order.getUserEmail());
            orderEventDto.setStatus(order.getOrderStatus().name());
            orderEventDto.setTotalAmount(order.getTotalAmount());

            kafkaProducerClient.sendMessage(
                    topic,
                    objectMapper.writeValueAsString(orderEventDto)
            );
        } catch (Exception exception) {
            System.out.println("Unable to publish order event for order id: " + order.getId());
        }
    }
}
