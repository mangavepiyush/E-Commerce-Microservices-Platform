package com.piyushmangave.orderservice.models;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Entity
@Getter
@Setter
public class OrderItem extends BaseModel implements Serializable {
    private Long productId;
    private String productName;
    @jakarta.persistence.Column(precision = 19, scale = 2)
    private BigDecimal priceAtPurchase;
    private Integer quantity;

    @ManyToOne(fetch = FetchType.LAZY)
    private Order order;
}
