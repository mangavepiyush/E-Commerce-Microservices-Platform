package com.piyushmangave.backendproject.services;

import com.piyushmangave.backendproject.dtos.fakestore.FakeStoreCreateProductRequestDto;
import com.piyushmangave.backendproject.dtos.fakestore.FakeStoreGetProductResponseDto;
import com.piyushmangave.backendproject.exceptions.ProductNotFoundException;
import com.piyushmangave.backendproject.models.Product;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Service("FakeStoreProductService")
public class ProductServiceFakeStoreImpl implements ProductService
{
    private RestTemplate restTemplate;

    public ProductServiceFakeStoreImpl(RestTemplate restTemplate)
    {
        this.restTemplate = restTemplate;
    }

    @Override
    public Product createProduct(Product product)
    {
        FakeStoreCreateProductRequestDto request = FakeStoreCreateProductRequestDto.fromProduct(product);

        FakeStoreGetProductResponseDto response = restTemplate.postForObject(
                "https://fakestoreapi.com/products",
                request,
                FakeStoreGetProductResponseDto.class
        );

        return response.toProduct();
    }

    @Override
    public List<Product> getAllProducts()
    {

        FakeStoreGetProductResponseDto[] response = restTemplate.getForObject(
            "https://fakestoreapi.com/products",
            FakeStoreGetProductResponseDto[].class
        );

        List<FakeStoreGetProductResponseDto> responseDtoList =
                Stream.of(response).toList();

        List<Product> products = new ArrayList<>();

        for (FakeStoreGetProductResponseDto fakeStoreGetProductResponseDto: responseDtoList)
        {
            products.add(fakeStoreGetProductResponseDto.toProduct());
        }

        return products;
    }

    @Override
    public Product getSingleProduct(Long productId) throws ProductNotFoundException
    {
        FakeStoreGetProductResponseDto response = restTemplate.getForObject(
            "https://fakestoreapi.com/products/" + productId,
            FakeStoreGetProductResponseDto.class
        );

        if(response == null)
        {
            throw new ProductNotFoundException();
        }

        return response.toProduct();
    }

    @Override
    public Product partialUpdateProduct(Long productId, Product product)
    {
        HttpEntity<FakeStoreCreateProductRequestDto> requestEntity = new HttpEntity<>(FakeStoreCreateProductRequestDto.fromProduct(product));
        ResponseEntity<FakeStoreGetProductResponseDto> responseEntity = restTemplate.exchange(
                "https://fakestoreapi.com/products/" + productId,
                HttpMethod.PATCH,
                requestEntity,
                FakeStoreGetProductResponseDto.class
        );

        return responseEntity.getBody().toProduct();
    }
}
