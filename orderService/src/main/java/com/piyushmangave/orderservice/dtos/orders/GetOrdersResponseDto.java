package com.piyushmangave.orderservice.dtos.orders;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class GetOrdersResponseDto {
    private List<GetOrderResponseDto.OrderDetailsDto> orders;
}
