package com.piyushmangave.backendproject.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.*;

@Getter
@Setter
@Entity
public class Category extends BaseModel implements Serializable
{
    @Column(nullable = false, unique = true)
    private String name;

    @Basic(fetch = FetchType.LAZY)
    private String description;

    @OneToMany
    private List<Product> featuredProducts;

    @OneToMany(mappedBy = "category")
    private List<Product> allProducts;

    @OneToOne(cascade = {})
    private Subcategory subcategories;

    private Integer countOfProducts;
}
