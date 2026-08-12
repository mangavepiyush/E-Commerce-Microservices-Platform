package com.piyushmangave.orderservice.dtos.orders;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrderEventDto {
    private Long orderId;
    private Long userId;
    private String userEmail;
    private String status;
    private Double totalAmount;
}
