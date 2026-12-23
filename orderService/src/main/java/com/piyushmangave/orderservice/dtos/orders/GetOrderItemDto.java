package com.piyushmangave.orderservice.dtos.orders;

import java.math.BigDecimal;

import com.piyushmangave.orderservice.models.OrderItem;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GetOrderItemDto {
    private Long id;
    private Long productId;
    private String productName;
    private BigDecimal priceAtPurchase;
    private Integer quantity;

    public static GetOrderItemDto fromOrderItem(OrderItem orderItem) {
        GetOrderItemDto dto = new GetOrderItemDto();
        dto.setId(orderItem.getId());
        dto.setProductId(orderItem.getProductId());
        dto.setProductName(orderItem.getProductName());
        dto.setPriceAtPurchase(orderItem.getPriceAtPurchase());
        dto.setQuantity(orderItem.getQuantity());
        return dto;
    }
}
