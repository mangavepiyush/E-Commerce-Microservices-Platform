package com.piyushmangave.inventoryservice.dtos.inventory;

import com.piyushmangave.inventoryservice.models.Inventory;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryDto {
    private Long id;
    private Long productId;
    private Integer availableQuantity;
    private Integer reservedQuantity;

    public static InventoryDto fromInventory(Inventory inventory) {
        InventoryDto dto = new InventoryDto();
        dto.setId(inventory.getId());
        dto.setProductId(inventory.getProductId());
        dto.setAvailableQuantity(inventory.getAvailableQuantity());
        dto.setReservedQuantity(inventory.getReservedQuantity());
        return dto;
    }
}
