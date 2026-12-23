package com.piyushmangave.backendproject.dtos.products;

import java.math.BigDecimal;

import com.piyushmangave.backendproject.models.Category;
import com.piyushmangave.backendproject.models.Product;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateProductDto
{
    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private String imageUrl;
    private String categoryName;

    public static CreateProductDto fromProduct(Product product)
    {
        CreateProductDto responseDto = new CreateProductDto();
        responseDto.setId(product.getId());
        responseDto.setDescription(product.getDescription());
        responseDto.setTitle(product.getTitle());
        responseDto.setPrice(product.getPrice());
        responseDto.setImageUrl(product.getImageUrl());

        return responseDto;
    }

    public Product toProduct()
    {
        Product product = new Product();
        product.setTitle(this.title);
        product.setDescription(this.description);
        product.setPrice(this.price);
        product.setImageUrl(this.imageUrl);
        Category category = new Category();
        category.setName(categoryName);
        product.setCategory(category);

        return product;
    }
}
