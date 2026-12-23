package com.piyushmangave.orderservice;

import org.springframework.web.client.HttpClientErrorException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpEntity;
import com.piyushmangave.orderservice.dtos.orders.CreateOrderItemDto;
import com.piyushmangave.orderservice.dtos.orders.CreateOrderRequestDto;
import com.piyushmangave.orderservice.dtos.orders.ShippingAddressDto;
import com.piyushmangave.orderservice.dtos.products.GetProductDto;
import com.piyushmangave.orderservice.dtos.products.GetProductResponseDto;
import com.piyushmangave.orderservice.dtos.payments.CreatePaymentLinkResponseDto;

import com.piyushmangave.orderservice.exceptions.OrderNotFoundException;
import com.piyushmangave.orderservice.models.Order;
import com.piyushmangave.orderservice.models.OrderItem;
import com.piyushmangave.orderservice.models.OrderStatus;
import com.piyushmangave.orderservice.repositories.OrderRepository;
import com.piyushmangave.orderservice.clients.KafkaProducerClient;
import com.piyushmangave.orderservice.services.OrderServiceDBImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OrderServiceTest {

    private OrderRepository orderRepository;
    private RestTemplate restTemplate;
    private KafkaProducerClient kafkaProducerClient;
    private ObjectMapper objectMapper;
    private OrderServiceDBImpl orderService;

    @BeforeEach
    void setUp() {
        orderRepository = mock(OrderRepository.class);
        restTemplate = mock(RestTemplate.class);
        kafkaProducerClient = mock(KafkaProducerClient.class);
        objectMapper = new ObjectMapper();

        orderService = new OrderServiceDBImpl(
                orderRepository,
                restTemplate,
                kafkaProducerClient,
                objectMapper
        );
    }

    @Test
    void testProcessPaymentSuccess_PaymentPendingToConfirmed() throws OrderNotFoundException {
        Order order = new Order();
        order.setId(100L);
        order.setOrderStatus(OrderStatus.PAYMENT_PENDING);
        order.setOrderItems(new ArrayList<>());

        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order updatedOrder = orderService.processPaymentSuccess(100L, "Bearer dummy_token");

        assertEquals(OrderStatus.CONFIRMED, updatedOrder.getOrderStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void testProcessPaymentSuccess_AlreadyConfirmed_ReturnsIdempotently() throws OrderNotFoundException {
        Order order = new Order();
        order.setId(100L);
        order.setOrderStatus(OrderStatus.CONFIRMED);

        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        Order updatedOrder = orderService.processPaymentSuccess(100L, "Bearer dummy_token");

        assertEquals(OrderStatus.CONFIRMED, updatedOrder.getOrderStatus());
        verify(restTemplate, never()).postForObject(anyString(), any(), any());
    }

    @Test
    void testProcessPaymentSuccess_AlreadyFailed_ThrowsIllegalStateException() {
        Order order = new Order();
        order.setId(100L);
        order.setOrderStatus(OrderStatus.FAILED);

        when(orderRepository.findById(100L)).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () ->
                orderService.processPaymentSuccess(100L, "Bearer dummy_token")
        );
    }

    @Test
    void testProcessPaymentFailure_PaymentPendingToFailed() throws OrderNotFoundException {
        Order order = new Order();
        order.setId(101L);
        order.setOrderStatus(OrderStatus.PAYMENT_PENDING);
        order.setOrderItems(new ArrayList<>());

        when(orderRepository.findById(101L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order updatedOrder = orderService.processPaymentFailure(101L, "Bearer dummy_token");

        assertEquals(OrderStatus.FAILED, updatedOrder.getOrderStatus());
        verify(orderRepository).save(order);
    }

    @Test
    void testProcessPaymentFailure_AlreadyConfirmed_ThrowsIllegalStateException() {
        Order order = new Order();
        order.setId(101L);
        order.setOrderStatus(OrderStatus.CONFIRMED);

        when(orderRepository.findById(101L)).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () ->
                orderService.processPaymentFailure(101L, "Bearer dummy_token")
        );
    }
    private CreateOrderRequestDto checkout() {
        CreateOrderItemDto item = new CreateOrderItemDto();
        item.setProductId(1L);
        item.setQuantity(100);
        CreateOrderRequestDto request = new CreateOrderRequestDto();
        request.setUserId(1L);
        request.setUserEmail("test@example.invalid");
        request.setCustomerName("Test");
        request.setShippingAddress(new ShippingAddressDto());
        request.setOrderItems(List.of(item));
        GetProductDto product = new GetProductDto();
        product.setId(1L);
        product.setPrice(new BigDecimal("19.99"));
        GetProductResponseDto response = new GetProductResponseDto();
        response.setProduct(product);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                eq(GetProductResponseDto.class), eq(1L))).thenReturn(ResponseEntity.ok(response));
        return request;
    }

    @Test
    void missingReservationAcknowledgementStopsCheckout() {
        var request = checkout();
        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request, "Bearer test"));
        verifyNoInteractions(orderRepository, kafkaProducerClient);
        verify(restTemplate, never()).postForObject(contains("/payments"), any(), any(Class.class));
    }

    @Test
    void exactTotalForHundredItems() {
        var request = checkout();
        when(restTemplate.postForObject(contains("/reservations"), any(), any(Class.class)))
                .thenReturn(new OrderServiceDBImpl.Reservation(1L, 0, 100));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CreatePaymentLinkResponseDto link = new CreatePaymentLinkResponseDto();
        link.setUrl("https://example.invalid/payment");
        when(restTemplate.postForObject(contains("/payments"), any(), eq(CreatePaymentLinkResponseDto.class)))
                .thenReturn(link);
        assertEquals(new BigDecimal("1999.00"), orderService.createOrder(request, "Bearer test").getTotalAmount());
    }

    @Test
    void laterStockConflictReleasesEarlierReservationWithoutCreatingOrder() {
        var request = checkout();
        var second = new CreateOrderItemDto();
        second.setProductId(2L);
        second.setQuantity(1);
        request.setOrderItems(List.of(request.getOrderItems().getFirst(), second));
        GetProductDto product = new GetProductDto();
        product.setId(2L);
        product.setPrice(new BigDecimal("12.50"));
        GetProductResponseDto response = new GetProductResponseDto();
        response.setProduct(product);
        when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class),
                eq(GetProductResponseDto.class), eq(2L))).thenReturn(ResponseEntity.ok(response));
        var conflict = HttpClientErrorException.create(HttpStatus.CONFLICT, "Insufficient inventory",
                new HttpHeaders(), null, null);
        when(restTemplate.postForObject(endsWith("/reservations"), any(), eq(OrderServiceDBImpl.Reservation.class)))
                .thenReturn(new OrderServiceDBImpl.Reservation(1L, 0, 100)).thenThrow(conflict);

        assertSame(conflict, assertThrows(HttpClientErrorException.class,
                () -> orderService.createOrder(request, "Bearer test")));
        verify(restTemplate).postForObject(endsWith("/reservations/release"), any(HttpEntity.class), eq(String.class));
        verify(restTemplate, never()).postForObject(endsWith("/payments"), any(), any(Class.class));
        verifyNoInteractions(orderRepository, kafkaProducerClient);
    }
}
