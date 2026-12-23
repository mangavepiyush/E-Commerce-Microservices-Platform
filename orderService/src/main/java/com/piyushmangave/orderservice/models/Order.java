package com.piyushmangave.orderservice.models;

import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
public class Order extends BaseModel implements Serializable {
    private Long userId;
    private String userEmail;

    @Enumerated(EnumType.STRING)
    private OrderStatus orderStatus;

    @jakarta.persistence.Column(precision = 19, scale = 2)
    private BigDecimal totalAmount;
    private String paymentLink;

    private String shippingFullName;
    private String shippingPhoneNumber;
    private String shippingAddressLine1;
    private String shippingAddressLine2;
    private String shippingCity;
    private String shippingState;
    private String shippingPostalCode;
    private String shippingCountry;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> orderItems = new ArrayList<>();
}
