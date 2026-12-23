package com.piyushmangave.backendproject.dtos.products;

import java.math.BigDecimal;

import com.piyushmangave.backendproject.models.Product;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateProductResponseDto
{
    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private String imageUrl;

    public static CreateProductResponseDto fromProduct(Product product)
    {
        CreateProductResponseDto responseDto = new CreateProductResponseDto();
        responseDto.setId(product.getId());
        responseDto.setDescription(product.getDescription());
        responseDto.setTitle(product.getTitle());
        responseDto.setPrice(product.getPrice());
        responseDto.setImageUrl(product.getImageUrl());

        return responseDto;
    }
}
