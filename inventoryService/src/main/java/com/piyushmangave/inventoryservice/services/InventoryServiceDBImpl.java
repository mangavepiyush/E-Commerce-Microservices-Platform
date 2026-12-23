package com.piyushmangave.inventoryservice.services;

import com.piyushmangave.inventoryservice.exceptions.InsufficientStockException;

import com.piyushmangave.inventoryservice.dtos.inventory.CreateInventoryRequestDto;
import com.piyushmangave.inventoryservice.dtos.inventory.UpdateInventoryRequestDto;
import com.piyushmangave.inventoryservice.exceptions.InventoryNotFoundException;
import com.piyushmangave.inventoryservice.models.Inventory;
import com.piyushmangave.inventoryservice.models.InventoryReservationLog;
import com.piyushmangave.inventoryservice.repositories.InventoryRepository;
import com.piyushmangave.inventoryservice.repositories.InventoryReservationLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Optional;

@Service("dbInventoryService")
public class InventoryServiceDBImpl implements InventoryService {
    private final InventoryRepository inventoryRepository;
    private final InventoryReservationLogRepository logRepository;

    public InventoryServiceDBImpl(
            InventoryRepository inventoryRepository,
            InventoryReservationLogRepository logRepository) {
        this.inventoryRepository = inventoryRepository;
        this.logRepository = logRepository;
    }

    @Override
    public Inventory getInventoryByProductId(Long productId) throws InventoryNotFoundException {
        Optional<Inventory> inventoryOptional = inventoryRepository.findByProductId(productId);
        if (inventoryOptional.isEmpty()) {
            throw new InventoryNotFoundException();
        }

        return inventoryOptional.get();
    }

    @Override
    public boolean checkAvailability(Long productId, Integer quantity) throws InventoryNotFoundException {
        Inventory inventory = getInventoryByProductId(productId);
        return inventory.getAvailableQuantity() >= quantity;
    }

    @Override
    @Transactional
    public Inventory createInventory(CreateInventoryRequestDto requestDto) {
        if (requestDto.getProductId() == null) {
            throw new RuntimeException("Product id is mandatory");
        }

        if (requestDto.getAvailableQuantity() == null || requestDto.getAvailableQuantity() < 0) {
            throw new RuntimeException("Available quantity should be zero or greater");
        }

        if (inventoryRepository.findByProductId(requestDto.getProductId()).isPresent()) {
            throw new RuntimeException("Inventory already exists for product id: " + requestDto.getProductId());
        }

        Inventory inventory = new Inventory();
        inventory.setProductId(requestDto.getProductId());
        inventory.setAvailableQuantity(requestDto.getAvailableQuantity());
        inventory.setReservedQuantity(0);
        inventory.setCreatedAt(new Date());
        inventory.setUpdatedAt(new Date());
        inventory.setIsDeleted(false);

        return inventoryRepository.save(inventory);
    }

    @Override
    @Transactional
    public Inventory updateInventory(Long productId, UpdateInventoryRequestDto requestDto) throws InventoryNotFoundException {
        Inventory inventory = getInventoryByProductId(productId);

        if (requestDto.getAvailableQuantity() == null || requestDto.getAvailableQuantity() < 0) {
            throw new RuntimeException("Available quantity should be zero or greater");
        }

        inventory.setAvailableQuantity(requestDto.getAvailableQuantity());
        inventory.setUpdatedAt(new Date());

        validateInventoryQuantities(inventory);
        return inventoryRepository.save(inventory);
    }

    @Override
    @Transactional
    public Inventory reserveInventory(Long productId, Integer quantity) throws InventoryNotFoundException {
        validateRequestedQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        if (inventory.getAvailableQuantity() < quantity) {
            throw new InsufficientStockException(productId);
        }

        inventory.setAvailableQuantity(inventory.getAvailableQuantity() - quantity);
        inventory.setReservedQuantity(inventory.getReservedQuantity() + quantity);
        inventory.setUpdatedAt(new Date());

        validateInventoryQuantities(inventory);
        return inventoryRepository.save(inventory);
    }

    @Override
    @Transactional
    public Inventory releaseInventory(Long productId, Integer quantity) throws InventoryNotFoundException {
        validateRequestedQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        if (inventory.getReservedQuantity() < quantity) {
            throw new RuntimeException("Reserved quantity is less than requested release quantity");
        }

        inventory.setAvailableQuantity(inventory.getAvailableQuantity() + quantity);
        inventory.setReservedQuantity(inventory.getReservedQuantity() - quantity);
        inventory.setUpdatedAt(new Date());

        validateInventoryQuantities(inventory);
        return inventoryRepository.save(inventory);
    }

    @Override
    @Transactional
    public Inventory releaseInventory(Long productId, Integer quantity, Long orderId) throws InventoryNotFoundException {
        if (orderId != null && logRepository.findByOrderIdAndProductIdAndOperationType(orderId, productId, "RELEASE").isPresent()) {
            System.out.println("Inventory release for orderId " + orderId + " and productId " + productId + " already processed. Returning idempotently.");
            return getInventoryByProductId(productId);
        }

        Inventory inventory = releaseInventory(productId, quantity);

        if (orderId != null) {
            InventoryReservationLog log = new InventoryReservationLog();
            log.setOrderId(orderId);
            log.setProductId(productId);
            log.setOperationType("RELEASE");
            log.setQuantity(quantity);
            log.setCreatedAt(new Date());
            logRepository.save(log);
        }

        return inventory;
    }

    @Override
    @Transactional
    public Inventory confirmInventory(Long productId, Integer quantity) throws InventoryNotFoundException {
        validateRequestedQuantity(quantity);

        Inventory inventory = getInventoryForUpdate(productId);

        if (inventory.getReservedQuantity() < quantity) {
            throw new RuntimeException("Reserved quantity is less than requested confirm quantity");
        }

        inventory.setReservedQuantity(inventory.getReservedQuantity() - quantity);
        inventory.setUpdatedAt(new Date());

        validateInventoryQuantities(inventory);
        return inventoryRepository.save(inventory);
    }

    @Override
    @Transactional
    public Inventory confirmInventory(Long productId, Integer quantity, Long orderId) throws InventoryNotFoundException {
        if (orderId != null && logRepository.findByOrderIdAndProductIdAndOperationType(orderId, productId, "CONFIRM").isPresent()) {
            System.out.println("Inventory confirmation for orderId " + orderId + " and productId " + productId + " already processed. Returning idempotently.");
            return getInventoryByProductId(productId);
        }

        Inventory inventory = confirmInventory(productId, quantity);

        if (orderId != null) {
            InventoryReservationLog log = new InventoryReservationLog();
            log.setOrderId(orderId);
            log.setProductId(productId);
            log.setOperationType("CONFIRM");
            log.setQuantity(quantity);
            log.setCreatedAt(new Date());
            logRepository.save(log);
        }

        return inventory;
    }

    private Inventory getInventoryForUpdate(Long productId) throws InventoryNotFoundException {
        Optional<Inventory> inventoryOptional = inventoryRepository.findByProductIdForUpdate(productId);
        if (inventoryOptional.isEmpty()) {
            throw new InventoryNotFoundException();
        }

        return inventoryOptional.get();
    }

    private void validateRequestedQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new RuntimeException("Quantity should be greater than zero");
        }
    }

    private void validateInventoryQuantities(Inventory inventory) {
        if (inventory.getAvailableQuantity() < 0) {
            throw new RuntimeException("Available quantity cannot be negative");
        }

        if (inventory.getReservedQuantity() < 0) {
            throw new RuntimeException("Reserved quantity cannot be negative");
        }
    }
}
