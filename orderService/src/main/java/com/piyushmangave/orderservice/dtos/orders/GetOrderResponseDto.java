package com.piyushmangave.orderservice.dtos.orders;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.piyushmangave.orderservice.models.Order;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GetOrderResponseDto {
    private OrderDetailsDto order;

    @Getter
    @Setter
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class OrderDetailsDto {
        private Long id;
        private Long userId;
        private String userEmail;
        private String status;
        private BigDecimal totalAmount;
        private String paymentLink;
        private ShippingAddressDto shippingAddress;
        private Date createdAt;
        private Date updatedAt;
        private List<GetOrderItemDto> orderItems;

        public static OrderDetailsDto fromOrder(Order order) {
            OrderDetailsDto dto = new OrderDetailsDto();
            dto.setId(order.getId());
            dto.setUserId(order.getUserId());
            dto.setUserEmail(order.getUserEmail());
            dto.setStatus(order.getOrderStatus().name());
            dto.setTotalAmount(order.getTotalAmount());
            dto.setPaymentLink(order.getPaymentLink());
            dto.setCreatedAt(order.getCreatedAt());
            dto.setUpdatedAt(order.getUpdatedAt());

            ShippingAddressDto shippingAddressDto = new ShippingAddressDto();
            shippingAddressDto.setFullName(order.getShippingFullName());
            shippingAddressDto.setPhoneNumber(order.getShippingPhoneNumber());
            shippingAddressDto.setAddressLine1(order.getShippingAddressLine1());
            shippingAddressDto.setAddressLine2(order.getShippingAddressLine2());
            shippingAddressDto.setCity(order.getShippingCity());
            shippingAddressDto.setState(order.getShippingState());
            shippingAddressDto.setPostalCode(order.getShippingPostalCode());
            shippingAddressDto.setCountry(order.getShippingCountry());
            dto.setShippingAddress(shippingAddressDto);

            List<GetOrderItemDto> orderItemDtos = new ArrayList<>();
            for (com.piyushmangave.orderservice.models.OrderItem orderItem : order.getOrderItems()) {
                orderItemDtos.add(GetOrderItemDto.fromOrderItem(orderItem));
            }
            dto.setOrderItems(orderItemDtos);

            return dto;
        }
    }
}
