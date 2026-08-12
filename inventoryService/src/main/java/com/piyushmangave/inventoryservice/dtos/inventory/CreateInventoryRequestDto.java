package com.piyushmangave.inventoryservice.dtos.inventory;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateInventoryRequestDto {
    private Long productId;
    private Integer availableQuantity;
}
