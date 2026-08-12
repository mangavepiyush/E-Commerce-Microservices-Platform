package com.piyushmangave.inventoryservice.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

@Entity
@Getter
@Setter
public class Inventory extends BaseModel implements Serializable {
    @Column(unique = true, nullable = false)
    private Long productId;

    private Integer availableQuantity;

    private Integer reservedQuantity;
}
