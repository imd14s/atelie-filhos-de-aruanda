package com.atelie.ecommerce.domain.exception;

/**
 * Exceção lançada quando não há estoque suficiente para realizar uma movimentação de saída.
 */
public class InsufficientStockException extends BusinessException {
    public InsufficientStockException(String message) {
        super(message);
    }
}
