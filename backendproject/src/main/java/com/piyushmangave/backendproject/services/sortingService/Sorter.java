package com.piyushmangave.backendproject.services.sortingService;

import com.piyushmangave.backendproject.models.Product;

import java.util.List;

public interface Sorter {
    List<Product> sort(List<Product> products);
}
