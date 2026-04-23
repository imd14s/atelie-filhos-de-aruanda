package com.atelie.ecommerce.application.service.inventory;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;

/**
 * Service for inventory management with race condition protection.
 * Implements optimistic and pessimistic locking strategies to prevent stock inconsistencies.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryGateway inventoryGateway;

    /**
     * API compatível com os Controllers/Services do projeto: registra movimentação
     * por VARIANTE com contexto (reason/source).
     * <p>
     * Para movimentações de saída (OUT), usa validação atômica com lock pessimista
     * para evitar race conditions e estoque negativo.
     *
     * @param variantId the variant identifier
     * @param type the movement type (IN or OUT)
     * @param quantity the quantity to move
     * @param reason the reason for the movement
     * @param source the source of the movement
     * @throws IllegalStateException if insufficient stock for OUT movement
     */
    @Transactional
    public void addMovement(UUID variantId, MovementType type, Integer quantity, String reason, String source) {

        if (variantId == null) {
            throw new IllegalArgumentException("variantId is required");
        }
        if (type == null) {
            throw new IllegalArgumentException("type is required");
        }
        if (quantity == null || quantity < 0) {
            throw new IllegalArgumentException("quantity must be >= 0");
        }

        // Para movimentações de saída, usa método com lock e validação atômica
        if (type == MovementType.OUT) {
            boolean success = decrementStockWithRetry(variantId, quantity, reason, source);
            if (!success) {
                throw new InsufficientStockException("Insufficient stock for variant: " + variantId);
            }
        } else {
            inventoryGateway.save(variantId, type, quantity, reason, source);
        }
    }

    /**
     * Decrementa o estoque com retry em caso de deadlock.
     * Implementa backoff exponencial para evitar sobrecarga.
     *
     * @param variantId the variant identifier
     * @param quantity the quantity to decrement
     * @param reason the reason for the movement
     * @param source the source of the movement
     * @return true if successful, false if insufficient stock
     */
    public boolean decrementStockWithRetry(UUID variantId, Integer quantity, String reason, String source) {
        return decrementStockWithRetry(variantId, quantity, reason, source, 3);
    }

    /**
     * Decrementa o estoque com retry configurável em caso de deadlock.
     *
     * @param variantId the variant identifier
     * @param quantity the quantity to decrement
     * @param reason the reason for the movement
     * @param source the source of the movement
     * @param maxRetries maximum number of retry attempts
     * @return true if successful, false if insufficient stock
     */
    public boolean decrementStockWithRetry(UUID variantId, Integer quantity, String reason, String source, int maxRetries) {
        int retryCount = 0;
        long backoffMs = 50; // Initial backoff 50ms

        while (retryCount < maxRetries) {
            try {
                Optional<?> result = executeDecrementWithLock(variantId, quantity, reason, source);
                return result.isPresent();
		} catch (CannotAcquireLockException | DeadlockLoserDataAccessException lockExc) {
                retryCount++;
                if (retryCount >= maxRetries) {
                    log.error("Failed to acquire lock after {} retries for variant {}", maxRetries, variantId);
                    throw new ConcurrentInventoryAccessException("Unable to acquire inventory lock after retries", lockExc);
                }

                log.warn("Lock acquisition failed (attempt {}/{}), retrying in {}ms", retryCount, maxRetries, backoffMs);
                try {
                    Thread.sleep(backoffMs);
                } catch (InterruptedException interruptedException) {
Thread.currentThread().interrupt();
throw new RuntimeException("Thread interrupted during retry", interruptedException);
}
                backoffMs *= 2; // Exponential backoff
            }
        }

        return false;
    }

    /**
     * Executa o decremento com lock pessimista em transação SERIALIZABLE.
     *
     * @param variantId the variant identifier
     * @param quantity the quantity to decrement
     * @param reason the reason for the movement
     * @param source the source of the movement
     * @return Optional containing the movement entity if successful
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    protected Optional<?> executeDecrementWithLock(UUID variantId, Integer quantity, String reason, String source) {
        return inventoryGateway.decrementStockWithValidation(variantId, quantity, reason, source);
    }

    /** Retorna o estoque atual calculado para uma variante. */
    public int getStock(UUID variantId) {
        if (variantId == null) {
            throw new IllegalArgumentException("variantId is required");
        }
        return inventoryGateway.getStock(variantId);
    }

    /**
     * Exception thrown when stock is insufficient for an operation.
     */
    public static class InsufficientStockException extends RuntimeException {
        public InsufficientStockException(String message) {
            super(message);
        }
    }

    /**
     * Exception thrown when unable to acquire inventory lock.
     */
    public static class ConcurrentInventoryAccessException extends RuntimeException {
        public ConcurrentInventoryAccessException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
