package com.piyushmangave.orderservice.dtos.products;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GetProductDto {
    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private String imageUrl;
}
