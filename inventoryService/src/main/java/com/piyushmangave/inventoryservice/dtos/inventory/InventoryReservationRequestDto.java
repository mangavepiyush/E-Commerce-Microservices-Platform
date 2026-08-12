package com.piyushmangave.inventoryservice.dtos.inventory;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryReservationRequestDto {
    private Long productId;
    private Integer quantity;
}
