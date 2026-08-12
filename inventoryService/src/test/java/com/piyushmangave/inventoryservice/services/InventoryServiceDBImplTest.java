package com.piyushmangave.inventoryservice.services;

import com.piyushmangave.inventoryservice.dtos.inventory.CreateInventoryRequestDto;
import com.piyushmangave.inventoryservice.dtos.inventory.UpdateInventoryRequestDto;
import com.piyushmangave.inventoryservice.exceptions.InventoryNotFoundException;
import com.piyushmangave.inventoryservice.models.Inventory;
import com.piyushmangave.inventoryservice.repositories.InventoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceDBImplTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private InventoryServiceDBImpl inventoryService;

    private Inventory inventory;

    @BeforeEach
    void setUp() {
        inventory = new Inventory();
        inventory.setId(1L);
        inventory.setProductId(100L);
        inventory.setAvailableQuantity(10);
        inventory.setReservedQuantity(0);
    }

    @Test
    void sufficientStockReservationSucceeds() throws InventoryNotFoundException {
        when(inventoryRepository.findByProductIdForUpdate(100L))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory updatedInventory = inventoryService.reserveInventory(100L, 3);

        assertEquals(7, updatedInventory.getAvailableQuantity());
        assertEquals(3, updatedInventory.getReservedQuantity());
    }

    @Test
    void insufficientStockReservationRejected() {
        when(inventoryRepository.findByProductIdForUpdate(100L))
                .thenReturn(Optional.of(inventory));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> inventoryService.reserveInventory(100L, 11));

        assertEquals("Insufficient inventory for product id: 100", exception.getMessage());
    }

    @Test
    void reservationUpdatesQuantitiesCorrectly() throws InventoryNotFoundException {
        when(inventoryRepository.findByProductIdForUpdate(100L))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory updatedInventory = inventoryService.reserveInventory(100L, 4);

        assertEquals(6, updatedInventory.getAvailableQuantity());
        assertEquals(4, updatedInventory.getReservedQuantity());
    }

    @Test
    void releaseRestoresQuantities() throws InventoryNotFoundException {
        inventory.setAvailableQuantity(7);
        inventory.setReservedQuantity(3);

        when(inventoryRepository.findByProductIdForUpdate(100L))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory updatedInventory = inventoryService.releaseInventory(100L, 3);

        assertEquals(10, updatedInventory.getAvailableQuantity());
        assertEquals(0, updatedInventory.getReservedQuantity());
    }

    @Test
    void confirmReducesReservedQuantity() throws InventoryNotFoundException {
        inventory.setAvailableQuantity(7);
        inventory.setReservedQuantity(3);

        when(inventoryRepository.findByProductIdForUpdate(100L))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory updatedInventory = inventoryService.confirmInventory(100L, 2);

        assertEquals(7, updatedInventory.getAvailableQuantity());
        assertEquals(1, updatedInventory.getReservedQuantity());
    }

    @Test
    void invalidReleaseRejected() {
        inventory.setAvailableQuantity(7);
        inventory.setReservedQuantity(3);

        when(inventoryRepository.findByProductIdForUpdate(100L))
                .thenReturn(Optional.of(inventory));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> inventoryService.releaseInventory(100L, 5));

        assertEquals("Reserved quantity is less than requested release quantity", exception.getMessage());
    }

    @Test
    void invalidConfirmRejected() {
        inventory.setAvailableQuantity(7);
        inventory.setReservedQuantity(3);

        when(inventoryRepository.findByProductIdForUpdate(100L))
                .thenReturn(Optional.of(inventory));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> inventoryService.confirmInventory(100L, 5));

        assertEquals("Reserved quantity is less than requested confirm quantity", exception.getMessage());
    }

    @Test
    void createInventoryInitializesReservedQuantityAsZero() {
        CreateInventoryRequestDto requestDto = new CreateInventoryRequestDto();
        requestDto.setProductId(101L);
        requestDto.setAvailableQuantity(20);

        when(inventoryRepository.findByProductId(101L))
                .thenReturn(Optional.empty());
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory createdInventory = inventoryService.createInventory(requestDto);

        assertEquals(101L, createdInventory.getProductId());
        assertEquals(20, createdInventory.getAvailableQuantity());
        assertEquals(0, createdInventory.getReservedQuantity());
    }

    @Test
    void updateInventoryChangesAvailableQuantity() throws InventoryNotFoundException {
        UpdateInventoryRequestDto requestDto = new UpdateInventoryRequestDto();
        requestDto.setAvailableQuantity(25);

        when(inventoryRepository.findByProductId(100L))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Inventory updatedInventory = inventoryService.updateInventory(100L, requestDto);

        assertEquals(25, updatedInventory.getAvailableQuantity());
        assertEquals(0, updatedInventory.getReservedQuantity());
    }
}
