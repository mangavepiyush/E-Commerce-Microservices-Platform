package com.piyushmangave.backendproject.dtos.products;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class GetAllProductsResponseDto
{
    private List<GetProductDto> products;
}
