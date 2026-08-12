package com.piyushmangave.cartservice.dtos.orders;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOrderResponseDto {
    private Long id;
    private String status;
    private Double totalAmount;
    private String paymentLink;
}
