package com.piyushmangave.paymentservice_backend.dtos;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreatePaymentLinkRequestDto {
    private String name;
    private Long orderId;
    private String email;
    private BigDecimal amount;
}
