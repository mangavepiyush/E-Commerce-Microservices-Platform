package com.piyushmangave.inventoryservice.dtos.inventory;

import com.piyushmangave.inventoryservice.models.Inventory;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateInventoryResponseDto {
    private Long id;
    private Long productId;
    private Integer availableQuantity;
    private Integer reservedQuantity;

    public static CreateInventoryResponseDto fromInventory(Inventory inventory) {
        CreateInventoryResponseDto dto = new CreateInventoryResponseDto();
        dto.setId(inventory.getId());
        dto.setProductId(inventory.getProductId());
        dto.setAvailableQuantity(inventory.getAvailableQuantity());
        dto.setReservedQuantity(inventory.getReservedQuantity());
        return dto;
    }
}
