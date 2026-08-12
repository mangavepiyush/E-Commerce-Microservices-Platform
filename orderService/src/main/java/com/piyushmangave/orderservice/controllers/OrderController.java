package com.piyushmangave.orderservice.controllers;

import com.piyushmangave.orderservice.dtos.orders.CancelOrderResponseDto;
import com.piyushmangave.orderservice.dtos.orders.CreateOrderRequestDto;
import com.piyushmangave.orderservice.dtos.orders.CreateOrderResponseDto;
import com.piyushmangave.orderservice.dtos.orders.GetOrderResponseDto;
import com.piyushmangave.orderservice.dtos.orders.GetOrdersResponseDto;
import com.piyushmangave.orderservice.exceptions.OrderNotFoundException;
import com.piyushmangave.orderservice.models.Order;
import com.piyushmangave.orderservice.services.OrderService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(@Qualifier("dbOrderService") OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("")
    public CreateOrderResponseDto createOrder(
            @RequestBody CreateOrderRequestDto requestDto,
            @RequestHeader("Authorization") String authorizationHeader,
            Authentication authentication) {

        if (authentication != null &&
                authentication.getPrincipal() instanceof Jwt jwt &&
                jwt.getClaim("user_id") != null &&
                !authentication.getAuthorities().stream().anyMatch(
                        authority -> authority.getAuthority().equals("ROLE_ADMIN")
                )) {
            Long tokenUserId = jwt.getClaim("user_id");
            if (!tokenUserId.equals(requestDto.getUserId())) {
                throw new RuntimeException("User is not allowed to create order for another user");
            }
        }

        Order createdOrder = orderService.createOrder(requestDto, authorizationHeader);
        return CreateOrderResponseDto.fromOrder(createdOrder);
    }

    @GetMapping("/{id}")
    public GetOrderResponseDto getOrderById(
            @PathVariable("id") Long id,
            Authentication authentication) throws OrderNotFoundException {

        Order order = orderService.getOrderById(id);
        validateAccess(authentication, order.getUserId());

        GetOrderResponseDto responseDto = new GetOrderResponseDto();
        responseDto.setOrder(GetOrderResponseDto.OrderDetailsDto.fromOrder(order));
        return responseDto;
    }

    @GetMapping("/user/{userId}")
    public GetOrdersResponseDto getOrdersByUserId(
            @PathVariable("userId") Long userId,
            Authentication authentication) {

        validateAccess(authentication, userId);

        List<Order> orders = orderService.getOrdersByUserId(userId);
        GetOrdersResponseDto responseDto = new GetOrdersResponseDto();
        List<GetOrderResponseDto.OrderDetailsDto> orderDtos = new ArrayList<>();

        for (Order order : orders) {
            orderDtos.add(GetOrderResponseDto.OrderDetailsDto.fromOrder(order));
        }

        responseDto.setOrders(orderDtos);
        return responseDto;
    }

    @PostMapping("/{id}/cancel")
    public CancelOrderResponseDto cancelOrder(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String authorizationHeader,
            Authentication authentication) throws OrderNotFoundException {

        Order order = orderService.getOrderById(id);
        validateAccess(authentication, order.getUserId());

        Order cancelledOrder = orderService.cancelOrder(id, authorizationHeader);
        return CancelOrderResponseDto.fromOrder(cancelledOrder);
    }

    @PostMapping("/{id}/payment-success")
    public CreateOrderResponseDto paymentSuccess(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String authorizationHeader,
            Authentication authentication) throws OrderNotFoundException {
        validateAccess(authentication, null);
        Order updatedOrder = orderService.processPaymentSuccess(id, authorizationHeader);
        return CreateOrderResponseDto.fromOrder(updatedOrder);
    }

    @PostMapping("/{id}/payment-failed")
    public CreateOrderResponseDto paymentFailed(
            @PathVariable("id") Long id,
            @RequestHeader("Authorization") String authorizationHeader,
            Authentication authentication) throws OrderNotFoundException {
        validateAccess(authentication, null);
        Order updatedOrder = orderService.processPaymentFailure(id, authorizationHeader);
        return CreateOrderResponseDto.fromOrder(updatedOrder);
    }

    private void validateAccess(Authentication authentication, Long userId) {
        if (authentication == null) {
            return;
        }

        boolean isAdmin = authentication.getAuthorities()
                .stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return;
        }

        if (authentication.getPrincipal() instanceof Jwt jwt &&
                jwt.getClaim("user_id") != null) {
            Long tokenUserId = jwt.getClaim("user_id");
            if (!tokenUserId.equals(userId)) {
                throw new RuntimeException("User is not allowed to access this order");
            }
        }
    }
}
