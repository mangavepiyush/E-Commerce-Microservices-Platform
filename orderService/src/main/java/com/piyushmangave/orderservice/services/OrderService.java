package com.piyushmangave.orderservice.services;

import com.piyushmangave.orderservice.dtos.orders.CreateOrderRequestDto;
import com.piyushmangave.orderservice.exceptions.OrderNotFoundException;
import com.piyushmangave.orderservice.models.Order;

import java.util.List;

public interface OrderService {
    Order createOrder(CreateOrderRequestDto requestDto, String authorizationHeader);

    Order getOrderById(Long id) throws OrderNotFoundException;

    List<Order> getOrdersByUserId(Long userId);

    Order cancelOrder(Long id, String authorizationHeader) throws OrderNotFoundException;

    Order processPaymentSuccess(Long id, String authorizationHeader) throws OrderNotFoundException;

    Order processPaymentFailure(Long id, String authorizationHeader) throws OrderNotFoundException;
}
