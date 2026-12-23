package com.piyushmangave.orderservice.dtos.orders;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderEventDto {
    private Long orderId;
    private Long userId;
    private String userEmail;
    private String status;
    private BigDecimal totalAmount;
}
