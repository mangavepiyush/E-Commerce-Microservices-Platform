package com.piyushmangave.backendproject.controllers;

import java.math.BigDecimal;

import com.piyushmangave.backendproject.dtos.products.GetProductDto;
import com.piyushmangave.backendproject.dtos.products.GetProductResponseDto;
import com.piyushmangave.backendproject.exceptions.ProductNotFoundException;
import com.piyushmangave.backendproject.services.ProductService;
import com.piyushmangave.backendproject.services.ProductServiceDBImpl;


import com.piyushmangave.backendproject.exceptions.ProductNotFoundException;
import com.piyushmangave.backendproject.models.Category;
import com.piyushmangave.backendproject.models.Product;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.*;

@Service("stubProductService")
public class ProductServiceStubImpl implements ProductService {

    private final Map<Long, Product> productMap = new HashMap<>();

    public ProductServiceStubImpl() {
        Category category = new Category();
        category.setName("Mobiles");

        Product product = new Product();
        product.setId(1L);
        product.setTitle("iPhone 16");
        product.setDescription("Apple Phone");
        product.setPrice(BigDecimal.valueOf(100000));
        product.setCategory(category);

        productMap.put(product.getId(), product);
    }

    @Override
    public Product createProduct(Product product) {
        Long id = (long) (productMap.size() + 1);
        product.setId(id);

        productMap.put(id, product);

        return product;
    }

    @Override
    public List<Product> getAllProducts() {
        return new ArrayList<>(productMap.values());
    }

    @Override
    public Product getSingleProduct(Long productId) throws ProductNotFoundException {

        Product product = productMap.get(productId);

        if (product == null) {
            throw new ProductNotFoundException();
        }

        return product;
    }

    @Override
    public Product partialUpdateProduct(Long productId,
                                        Product updatedProduct)
            throws ProductNotFoundException {

        Product existingProduct = productMap.get(productId);

        if (existingProduct == null) {
            throw new ProductNotFoundException();
        }

        if (updatedProduct.getTitle() != null) {
            existingProduct.setTitle(updatedProduct.getTitle());
        }

        if (updatedProduct.getDescription() != null) {
            existingProduct.setDescription(updatedProduct.getDescription());
        }

        if (updatedProduct.getPrice() != null) {
            existingProduct.setPrice(updatedProduct.getPrice());
        }

        if (updatedProduct.getCategory() != null) {
            existingProduct.setCategory(updatedProduct.getCategory());
        }

        productMap.put(productId, existingProduct);

        return existingProduct;
    }
}
