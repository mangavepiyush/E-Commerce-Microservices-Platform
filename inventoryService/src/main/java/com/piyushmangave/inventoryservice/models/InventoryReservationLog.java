package com.piyushmangave.inventoryservice.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

@Entity
@Table(name = "inventory_reservation_logs", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"order_id", "product_id", "operation_type"})
})
@Getter
@Setter
public class InventoryReservationLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "operation_type", nullable = false)
    private String operationType;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "created_at", nullable = false)
    private Date createdAt;
}
