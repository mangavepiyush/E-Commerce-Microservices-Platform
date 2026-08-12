package com.piyushmangave.orderservice.dtos.products;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GetProductResponseDto {
    private GetProductDto product;
}
