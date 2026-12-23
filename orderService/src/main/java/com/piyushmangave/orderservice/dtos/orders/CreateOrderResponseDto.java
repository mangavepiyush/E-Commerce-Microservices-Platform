package com.piyushmangave.orderservice.dtos.orders;

import java.math.BigDecimal;

import com.piyushmangave.orderservice.models.Order;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOrderResponseDto {
    private Long id;
    private String status;
    private BigDecimal totalAmount;
    private String paymentLink;

    public static CreateOrderResponseDto fromOrder(Order order) {
        CreateOrderResponseDto responseDto = new CreateOrderResponseDto();
        responseDto.setId(order.getId());
        responseDto.setStatus(order.getOrderStatus().name());
        responseDto.setTotalAmount(order.getTotalAmount());
        responseDto.setPaymentLink(order.getPaymentLink());
        return responseDto;
    }
}
