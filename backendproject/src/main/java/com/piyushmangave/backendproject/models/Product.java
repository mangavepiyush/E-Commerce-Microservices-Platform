package com.piyushmangave.backendproject.models;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@Entity
public class Product extends BaseModel implements Serializable {
    private String title;
    private String description;
    @jakarta.persistence.Column(precision = 19, scale = 2)
    private BigDecimal price;
    private String imageUrl;
    @ManyToOne
    private Category category;
}
