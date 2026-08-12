package com.piyushmangave.cartservice.services;

import com.piyushmangave.cartservice.dtos.cart.CheckoutRequestDto;
import com.piyushmangave.cartservice.dtos.cart.CheckoutResponseDto;
import com.piyushmangave.cartservice.models.Cart;

public interface CartService {
    Cart getCart(Long userId);

    Cart addItem(Long userId, Long productId, Integer quantity, String authorizationHeader);

    Cart updateItem(Long userId, Long productId, Integer quantity);

    Cart removeItem(Long userId, Long productId);

    void clearCart(Long userId);

    CheckoutResponseDto checkout(Long userId, String userEmail, CheckoutRequestDto requestDto, String authorizationHeader);
}
