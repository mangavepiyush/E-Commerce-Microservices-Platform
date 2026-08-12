package com.piyushmangave.inventoryservice.services;

import com.piyushmangave.inventoryservice.dtos.inventory.CreateInventoryRequestDto;
import com.piyushmangave.inventoryservice.dtos.inventory.UpdateInventoryRequestDto;
import com.piyushmangave.inventoryservice.exceptions.InventoryNotFoundException;
import com.piyushmangave.inventoryservice.models.Inventory;

public interface InventoryService {
    Inventory getInventoryByProductId(Long productId) throws InventoryNotFoundException;

    boolean checkAvailability(Long productId, Integer quantity) throws InventoryNotFoundException;

    Inventory createInventory(CreateInventoryRequestDto requestDto);

    Inventory updateInventory(Long productId, UpdateInventoryRequestDto requestDto) throws InventoryNotFoundException;

    Inventory reserveInventory(Long productId, Integer quantity) throws InventoryNotFoundException;

    Inventory releaseInventory(Long productId, Integer quantity) throws InventoryNotFoundException;

    Inventory releaseInventory(Long productId, Integer quantity, Long orderId) throws InventoryNotFoundException;

    Inventory confirmInventory(Long productId, Integer quantity) throws InventoryNotFoundException;

    Inventory confirmInventory(Long productId, Integer quantity, Long orderId) throws InventoryNotFoundException;
}
