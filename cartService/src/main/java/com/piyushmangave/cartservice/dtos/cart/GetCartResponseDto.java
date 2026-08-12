package com.piyushmangave.cartservice.dtos.cart;

import com.piyushmangave.cartservice.models.Cart;
import com.piyushmangave.cartservice.models.CartItem;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class GetCartResponseDto {
    private Long userId;
    private List<CartItemDto> items;

    public static GetCartResponseDto fromCart(Cart cart) {
        GetCartResponseDto dto = new GetCartResponseDto();
        dto.setUserId(cart.getUserId());

        List<CartItemDto> itemDtos = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            itemDtos.add(CartItemDto.fromCartItem(item));
        }

        dto.setItems(itemDtos);
        return dto;
    }
}
