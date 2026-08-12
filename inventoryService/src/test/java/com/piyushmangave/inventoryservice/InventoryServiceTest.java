package com.piyushmangave.inventoryservice;

import com.piyushmangave.inventoryservice.exceptions.InventoryNotFoundException;
import com.piyushmangave.inventoryservice.models.Inventory;
import com.piyushmangave.inventoryservice.models.InventoryReservationLog;
import com.piyushmangave.inventoryservice.repositories.InventoryRepository;
import com.piyushmangave.inventoryservice.repositories.InventoryReservationLogRepository;
import com.piyushmangave.inventoryservice.services.InventoryServiceDBImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InventoryServiceTest {

    private InventoryRepository inventoryRepository;
    private InventoryReservationLogRepository logRepository;
    private InventoryServiceDBImpl inventoryService;

    @BeforeEach
    void setUp() {
        inventoryRepository = mock(InventoryRepository.class);
        logRepository = mock(InventoryReservationLogRepository.class);

        inventoryService = new InventoryServiceDBImpl(
                inventoryRepository,
                logRepository
        );
    }

    @Test
    void testConfirmInventory_FirstTime_Success() throws InventoryNotFoundException {
        Inventory inventory = new Inventory();
        inventory.setProductId(1L);
        inventory.setAvailableQuantity(10);
        inventory.setReservedQuantity(5);

        when(logRepository.findByOrderIdAndProductIdAndOperationType(50L, 1L, "CONFIRM")).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductIdForUpdate(1L)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Inventory updated = inventoryService.confirmInventory(1L, 2, 50L);

        assertEquals(3, updated.getReservedQuantity());
        verify(inventoryRepository).save(inventory);
        verify(logRepository).save(any(InventoryReservationLog.class));
    }

    @Test
    void testConfirmInventory_DuplicateOrderId_ReturnsIdempotently() throws InventoryNotFoundException {
        Inventory inventory = new Inventory();
        inventory.setProductId(1L);
        inventory.setAvailableQuantity(10);
        inventory.setReservedQuantity(3);

        InventoryReservationLog existingLog = new InventoryReservationLog();
        existingLog.setOrderId(50L);

        when(logRepository.findByOrderIdAndProductIdAndOperationType(50L, 1L, "CONFIRM")).thenReturn(Optional.of(existingLog));
        when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));

        Inventory updated = inventoryService.confirmInventory(1L, 2, 50L);

        assertEquals(3, updated.getReservedQuantity());
        verify(inventoryRepository, never()).save(any());
        verify(logRepository, never()).save(any());
    }

    @Test
    void testReleaseInventory_FirstTime_Success() throws InventoryNotFoundException {
        Inventory inventory = new Inventory();
        inventory.setProductId(1L);
        inventory.setAvailableQuantity(10);
        inventory.setReservedQuantity(5);

        when(logRepository.findByOrderIdAndProductIdAndOperationType(51L, 1L, "RELEASE")).thenReturn(Optional.empty());
        when(inventoryRepository.findByProductIdForUpdate(1L)).thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Inventory updated = inventoryService.releaseInventory(1L, 2, 51L);

        assertEquals(12, updated.getAvailableQuantity());
        assertEquals(3, updated.getReservedQuantity());
        verify(inventoryRepository).save(inventory);
        verify(logRepository).save(any(InventoryReservationLog.class));
    }
}
