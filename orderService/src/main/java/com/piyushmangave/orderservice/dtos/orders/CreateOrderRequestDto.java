package com.piyushmangave.orderservice.dtos.orders;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class CreateOrderRequestDto {
    private Long userId;
    private String userEmail;
    private String customerName;
    private ShippingAddressDto shippingAddress;
    private List<CreateOrderItemDto> orderItems;
}
