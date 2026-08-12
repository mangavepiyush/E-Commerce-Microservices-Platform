package com.piyushmangave.cartservice.controllers;

import com.piyushmangave.cartservice.dtos.cart.AddCartItemRequestDto;
import com.piyushmangave.cartservice.dtos.cart.CheckoutRequestDto;
import com.piyushmangave.cartservice.dtos.cart.CheckoutResponseDto;
import com.piyushmangave.cartservice.dtos.cart.GetCartResponseDto;
import com.piyushmangave.cartservice.dtos.cart.UpdateCartItemRequestDto;
import com.piyushmangave.cartservice.models.Cart;
import com.piyushmangave.cartservice.services.CartService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cart")
public class CartController {
    private final CartService cartService;

    public CartController(@Qualifier("redisCartService") CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("")
    public GetCartResponseDto getCurrentCart(Authentication authentication) {
        Jwt jwt = getJwt(authentication);
        Cart cart = cartService.getCart(getMandatoryUserId(jwt));
        return GetCartResponseDto.fromCart(cart);
    }

    @PostMapping("/items")
    public GetCartResponseDto addCartItem(
            @RequestBody AddCartItemRequestDto requestDto,
            @RequestHeader("Authorization") String authorizationHeader,
            Authentication authentication) {
        Jwt jwt = getJwt(authentication);
        Cart cart = cartService.addItem(
                getMandatoryUserId(jwt),
                requestDto.getProductId(),
                requestDto.getQuantity(),
                authorizationHeader
        );
        return GetCartResponseDto.fromCart(cart);
    }

    @PatchMapping("/items/{productId}")
    public GetCartResponseDto updateCartItem(
            @PathVariable("productId") Long productId,
            @RequestBody UpdateCartItemRequestDto requestDto,
            Authentication authentication) {
        Jwt jwt = getJwt(authentication);
        Cart cart = cartService.updateItem(
                getMandatoryUserId(jwt),
                productId,
                requestDto.getQuantity()
        );
        return GetCartResponseDto.fromCart(cart);
    }

    @DeleteMapping("/items/{productId}")
    public GetCartResponseDto removeCartItem(
            @PathVariable("productId") Long productId,
            Authentication authentication) {
        Jwt jwt = getJwt(authentication);
        Cart cart = cartService.removeItem(getMandatoryUserId(jwt), productId);
        return GetCartResponseDto.fromCart(cart);
    }

    @DeleteMapping("")
    public GetCartResponseDto clearCart(Authentication authentication) {
        Jwt jwt = getJwt(authentication);
        cartService.clearCart(getMandatoryUserId(jwt));
        return GetCartResponseDto.fromCart(new Cart(getMandatoryUserId(jwt)));
    }

    @PostMapping("/checkout")
    public CheckoutResponseDto checkout(
            @RequestBody CheckoutRequestDto requestDto,
            @RequestHeader("Authorization") String authorizationHeader,
            Authentication authentication) {
        Jwt jwt = getJwt(authentication);
        return cartService.checkout(
                getMandatoryUserId(jwt),
                getMandatoryUserEmail(jwt),
                requestDto,
                authorizationHeader
        );
    }

    private Jwt getJwt(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new RuntimeException("Authenticated user context is required");
        }
        return jwt;
    }

    private Long getMandatoryUserId(Jwt jwt) {
        Long userId = jwt.getClaim("user_id");
        if (userId == null) {
            throw new RuntimeException("user_id claim is required to access cart");
        }
        return userId;
    }

    private String getMandatoryUserEmail(Jwt jwt) {
        String email = jwt.getClaim("email");
        if (email == null || email.isBlank()) {
            throw new RuntimeException("email claim is required for checkout");
        }
        return email;
    }
}
