package com.piyushmangave.backendproject.services;

import com.piyushmangave.backendproject.exceptions.ProductNotFoundException;
import com.piyushmangave.backendproject.models.Product;

import java.util.List;

public interface ProductService
{
    Product createProduct(Product product);

    List<Product> getAllProducts();

    Product getSingleProduct(Long productId) throws ProductNotFoundException;

    Product partialUpdateProduct(Long productId, Product product) throws ProductNotFoundException;
}
