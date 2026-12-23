package com.piyushmangave.backendproject.services.filteringService;

import com.piyushmangave.backendproject.models.Product;

import java.util.List;

public interface Filter {

    List<Product> apply(List<Product> products,
                        List<String> allowedValues);
}
