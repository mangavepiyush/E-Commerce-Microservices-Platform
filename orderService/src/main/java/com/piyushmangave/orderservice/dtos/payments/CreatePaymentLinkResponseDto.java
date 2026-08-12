package com.piyushmangave.orderservice.dtos.payments;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreatePaymentLinkResponseDto {
    private String url;
}
