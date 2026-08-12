package com.piyushmangave.cartservice.dtos.orders;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOrderItemDto {
    private Long productId;
    private Integer quantity;
}
