package com.piyushmangave.backendproject.dtos.products;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.piyushmangave.backendproject.models.Product;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class GetProductDto
{
    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private String imageUrl;

    public static GetProductDto from(Product product)
    {
        GetProductDto getProductResponseDto = new GetProductDto();
        getProductResponseDto.setId(product.getId());
        getProductResponseDto.setDescription(product.getDescription());
        getProductResponseDto.setImageUrl(product.getImageUrl());
        getProductResponseDto.setPrice(product.getPrice());
        getProductResponseDto.setTitle(product.getTitle());

        return getProductResponseDto;
    }
}
