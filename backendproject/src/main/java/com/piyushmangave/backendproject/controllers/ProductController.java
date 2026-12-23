package com.piyushmangave.backendproject.controllers;

import com.piyushmangave.backendproject.dtos.products.*;
import com.piyushmangave.backendproject.exceptions.ProductNotFoundException;
import com.piyushmangave.backendproject.models.Product;
import com.piyushmangave.backendproject.services.ProductService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/products")
public class ProductController
{
    private ProductService productService;
    private RestTemplate restTemplate;

    public ProductController( @Qualifier("dbProductService") ProductService productService,RestTemplate restTemplate)
    {
        this.productService = productService;
        this.restTemplate = restTemplate;
    }

    @PostMapping("")
    public CreateProductResponseDto createProduct(@RequestHeader("Authorization") String token, @RequestBody CreateProductRequestDto createProductRequestDto)
    {
//        Boolean isAuthenticated = restTemplate.getForObject(
//                "http://userService/auth/validate?token=" + token,
//                Boolean.class
//        );
//
//        if(!isAuthenticated)
//        {
//            throw new RuntimeException("User is not authenticated");
//        }

        Product product = productService.createProduct(
                createProductRequestDto.toProduct()
        );

        return CreateProductResponseDto.fromProduct(
                product
        );
    }

    @GetMapping("")
    public GetAllProductsResponseDto getAllProducts()
    {
        List<Product> products = productService.getAllProducts();
        GetAllProductsResponseDto response = new GetAllProductsResponseDto();

        List<GetProductDto> getProductResponseDtos = new ArrayList<>();

        for (Product product: products)
        {
            getProductResponseDtos.add(GetProductDto.from(product));
        }

        response.setProducts(getProductResponseDtos);

        return response;
    }

    @GetMapping("/{id}")
    public GetProductResponseDto getSingleProduct(@PathVariable("id") Long id) throws ProductNotFoundException
    {
        Product product = productService.getSingleProduct(id);
        GetProductResponseDto response = new GetProductResponseDto();
        response.setProduct(GetProductDto.from(product));
        return response;
    }

    @DeleteMapping("/{id}")
    public void deleteProduct(@PathVariable("id") Long id)
    {

    }

    @PatchMapping("/{id}")
    public PatchProductResponseDto updateProduct(
            @PathVariable("id") Long productId,
            @RequestBody CreateProductDto productDto
    ) throws ProductNotFoundException
    {
        Product product = productService.partialUpdateProduct(
                productId,
                productDto.toProduct()
        );

        PatchProductResponseDto response = new PatchProductResponseDto();
        response.setProduct(GetProductDto.from(product));

        return response;
    }

    @PutMapping("")
    public void replaceProduct()
    {

    }
}
