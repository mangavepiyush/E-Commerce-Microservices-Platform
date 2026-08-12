package com.piyushmangave.cartservice.dtos.cart;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddCartItemRequestDto {
    private Long productId;
    private Integer quantity;
}
