package com.piyushmangave.cartservice.dtos.cart;

import com.piyushmangave.cartservice.models.CartItem;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CartItemDto {
    private Long productId;
    private Integer quantity;

    public static CartItemDto fromCartItem(CartItem cartItem) {
        CartItemDto dto = new CartItemDto();
        dto.setProductId(cartItem.getProductId());
        dto.setQuantity(cartItem.getQuantity());
        return dto;
    }
}
