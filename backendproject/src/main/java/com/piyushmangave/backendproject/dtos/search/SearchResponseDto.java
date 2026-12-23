package com.piyushmangave.backendproject.dtos.search;

import com.piyushmangave.backendproject.dtos.products.GetProductDto;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.domain.Page;

@Getter
@Setter
public class SearchResponseDto {
    private Page<GetProductDto> productsPage;
}
