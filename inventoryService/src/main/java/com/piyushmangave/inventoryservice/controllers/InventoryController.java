package com.piyushmangave.inventoryservice.controllers;

import com.piyushmangave.inventoryservice.dtos.inventory.*;
import com.piyushmangave.inventoryservice.exceptions.InventoryNotFoundException;
import com.piyushmangave.inventoryservice.models.Inventory;
import com.piyushmangave.inventoryservice.services.InventoryService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/inventory")
public class InventoryController {
    private final InventoryService inventoryService;

    public InventoryController(@Qualifier("dbInventoryService") InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/{productId}")
    public GetInventoryResponseDto getInventory(@PathVariable("productId") Long productId)
            throws InventoryNotFoundException {
        Inventory inventory = inventoryService.getInventoryByProductId(productId);

        GetInventoryResponseDto responseDto = new GetInventoryResponseDto();
        responseDto.setInventory(InventoryDto.fromInventory(inventory));
        return responseDto;
    }

    @GetMapping("/{productId}/availability")
    public CheckAvailabilityResponseDto checkAvailability(
            @PathVariable("productId") Long productId,
            @RequestParam("quantity") Integer quantity) throws InventoryNotFoundException {
        boolean isAvailable = inventoryService.checkAvailability(productId, quantity);

        CheckAvailabilityResponseDto responseDto = new CheckAvailabilityResponseDto();
        responseDto.setProductId(productId);
        responseDto.setRequestedQuantity(quantity);
        responseDto.setAvailable(isAvailable);
        return responseDto;
    }

    @PostMapping("")
    public CreateInventoryResponseDto createInventory(@RequestBody CreateInventoryRequestDto requestDto) {
        Inventory inventory = inventoryService.createInventory(requestDto);
        return CreateInventoryResponseDto.fromInventory(inventory);
    }

    @PatchMapping("/{productId}")
    public UpdateInventoryResponseDto updateInventory(
            @PathVariable("productId") Long productId,
            @RequestBody UpdateInventoryRequestDto requestDto) throws InventoryNotFoundException {
        Inventory inventory = inventoryService.updateInventory(productId, requestDto);
        return UpdateInventoryResponseDto.fromInventory(inventory);
    }

    @PostMapping("/reservations")
    public InventoryReservationResponseDto reserveInventory(
            @RequestBody InventoryReservationRequestDto requestDto) throws InventoryNotFoundException {
        Inventory inventory = inventoryService.reserveInventory(requestDto.getProductId(), requestDto.getQuantity());
        return InventoryReservationResponseDto.fromInventory(inventory);
    }

    @PostMapping("/reservations/release")
    public InventoryReservationResponseDto releaseInventory(
            @RequestBody InventoryReservationRequestDto requestDto,
            @RequestParam(value = "orderId", required = false) Long orderId) throws InventoryNotFoundException {
        Inventory inventory = inventoryService.releaseInventory(requestDto.getProductId(), requestDto.getQuantity(), orderId);
        return InventoryReservationResponseDto.fromInventory(inventory);
    }

    @PostMapping("/reservations/confirm")
    public InventoryReservationResponseDto confirmInventory(
            @RequestBody InventoryReservationRequestDto requestDto,
            @RequestParam(value = "orderId", required = false) Long orderId) throws InventoryNotFoundException {
        Inventory inventory = inventoryService.confirmInventory(requestDto.getProductId(), requestDto.getQuantity(), orderId);
        return InventoryReservationResponseDto.fromInventory(inventory);
    }
}
