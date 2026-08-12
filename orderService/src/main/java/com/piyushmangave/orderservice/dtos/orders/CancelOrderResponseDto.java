package com.piyushmangave.orderservice.dtos.orders;

import com.piyushmangave.orderservice.models.Order;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CancelOrderResponseDto {
    private Long id;
    private String status;

    public static CancelOrderResponseDto fromOrder(Order order) {
        CancelOrderResponseDto dto = new CancelOrderResponseDto();
        dto.setId(order.getId());
        dto.setStatus(order.getOrderStatus().name());
        return dto;
    }
}
