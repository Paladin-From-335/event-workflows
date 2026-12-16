package com.learn.inventory.exception;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(Long productId, int quantity) {
        super("Insufficient stock for productId=%d, requested quantity=%d".formatted(productId, quantity));
    }
}
