package com.piyushmangave.inventoryservice.dtos.inventory;

import com.piyushmangave.inventoryservice.models.Inventory;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateInventoryResponseDto {
    private Long id;
    private Long productId;
    private Integer availableQuantity;
    private Integer reservedQuantity;

    public static UpdateInventoryResponseDto fromInventory(Inventory inventory) {
        UpdateInventoryResponseDto dto = new UpdateInventoryResponseDto();
        dto.setId(inventory.getId());
        dto.setProductId(inventory.getProductId());
        dto.setAvailableQuantity(inventory.getAvailableQuantity());
        dto.setReservedQuantity(inventory.getReservedQuantity());
        return dto;
    }
}
