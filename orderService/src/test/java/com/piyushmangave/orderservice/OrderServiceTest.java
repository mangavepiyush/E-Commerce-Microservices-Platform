package com.piyushmangave.orderservice;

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
}
