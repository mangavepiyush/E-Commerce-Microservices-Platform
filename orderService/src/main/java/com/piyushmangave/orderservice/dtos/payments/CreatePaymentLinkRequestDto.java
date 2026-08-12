package com.piyushmangave.orderservice.dtos.payments;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreatePaymentLinkRequestDto {
    private String name;
    private Long orderId;
    private String email;
    private Double amount;
}
