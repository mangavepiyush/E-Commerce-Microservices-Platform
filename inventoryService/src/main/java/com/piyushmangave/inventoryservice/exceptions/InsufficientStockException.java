package com.piyushmangave.inventoryservice.exceptions;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(Long productId) {
        super("Insufficient inventory for product id: " + productId);
    }
}
