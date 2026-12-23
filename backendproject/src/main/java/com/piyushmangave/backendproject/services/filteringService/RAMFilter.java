package com.piyushmangave.backendproject.services.filteringService;

import com.piyushmangave.backendproject.models.Product;

import java.util.List;

public class RAMFilter implements Filter {

    @Override
    public List<Product> apply(List<Product> products, List<String> allowedValues) {
        return List.of();
    }
}
