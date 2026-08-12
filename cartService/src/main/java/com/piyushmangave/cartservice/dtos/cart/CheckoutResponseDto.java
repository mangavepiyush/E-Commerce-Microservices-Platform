package com.piyushmangave.cartservice.dtos.cart;

import com.piyushmangave.cartservice.dtos.orders.CreateOrderResponseDto;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CheckoutResponseDto {
    private CreateOrderResponseDto order;
    private Boolean cartCleared;
    private String message;
}
