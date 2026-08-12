package com.piyushmangave.inventoryservice.dtos.inventory;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CheckAvailabilityResponseDto {
    private Long productId;
    private Integer requestedQuantity;
    private boolean available;
}
