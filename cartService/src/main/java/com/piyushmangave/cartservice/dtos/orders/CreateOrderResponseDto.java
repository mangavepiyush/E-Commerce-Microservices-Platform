package com.piyushmangave.cartservice.dtos.orders;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOrderResponseDto {
    private Long id;
    private String status;
    private BigDecimal totalAmount;
    private String paymentLink;
}
