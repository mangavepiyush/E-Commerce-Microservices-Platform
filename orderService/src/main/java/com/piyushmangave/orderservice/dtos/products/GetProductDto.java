package com.piyushmangave.orderservice.dtos.products;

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
    private Double price;
    private String imageUrl;
}
