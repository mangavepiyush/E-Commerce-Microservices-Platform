package com.piyushmangave.inventoryservice.dtos.inventory;

import com.piyushmangave.inventoryservice.models.Inventory;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryReservationResponseDto {
    private Long productId;
    private Integer availableQuantity;
    private Integer reservedQuantity;

    public static InventoryReservationResponseDto fromInventory(Inventory inventory) {
        InventoryReservationResponseDto dto = new InventoryReservationResponseDto();
        dto.setProductId(inventory.getProductId());
        dto.setAvailableQuantity(inventory.getAvailableQuantity());
        dto.setReservedQuantity(inventory.getReservedQuantity());
        return dto;
    }
}
