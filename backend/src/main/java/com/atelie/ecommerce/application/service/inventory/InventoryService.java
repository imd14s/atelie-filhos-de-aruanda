package com.atelie.ecommerce.application.service.inventory;

import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.exception.InsufficientStockException;
import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;

/**
 * Service for inventory management with race condition protection.
 * Implements optimistic and pessimistic locking strategies to prevent stock inconsistencies.
 */
@Service
public class InventoryService {

	private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

	private static final String STOCK_ADJUSTMENT_REASON = "Ajuste manual de estoque";

	private final InventoryGateway inventoryGateway;

	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.StaffNotificationService staffNotificationService;
	@Autowired(required = false)
	private com.atelie.ecommerce.application.service.notification.AlertDeduplicationService alertDeduplicationService;

	public InventoryService(InventoryGateway inventoryGateway) {
		this.inventoryGateway = inventoryGateway;
	}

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
	public boolean decrementStockWithRetry(UUID variantId, Integer quantity, String reason, String source,
			int maxRetries) {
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
					sendStockNegativeAlert(variantId, quantity, "Lock acquisition failed after retries");
					throw new ConcurrentInventoryAccessException("Unable to acquire inventory lock after retries",
							lockExc);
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
	 * Registra no histórico a diferença entre o saldo anterior e o novo saldo
	 * definido manualmente pelo admin. Não altera o saldo da variante: o chamador
	 * já gravou o novo valor. Diferença zero não gera movimento.
	 *
	 * @param variantId     variante ajustada
	 * @param previousStock saldo antes do ajuste
	 * @param newStock      saldo depois do ajuste
	 * @param source        origem do ajuste (para rastreio)
	 */
	@Transactional
	public void recordStockAdjustment(UUID variantId, int previousStock, int newStock, String source) {
		if (variantId == null) {
			throw new IllegalArgumentException("variantId is required");
		}
		int delta = newStock - previousStock;
		if (delta == 0) {
			return;
		}
		MovementType type = delta > 0 ? MovementType.IN : MovementType.OUT;
		inventoryGateway.recordMovement(variantId, type, Math.abs(delta), STOCK_ADJUSTMENT_REASON, source);
	}

	private void sendStockNegativeAlert(UUID variantId, Integer quantity, String reason) {
		if (staffNotificationService == null || alertDeduplicationService == null) {
			return;
		}
		String alertKey = "STOCK_NEGATIVE:" + (variantId == null ? "NA" : variantId.toString());
		if (!alertDeduplicationService.shouldSend(alertKey, com.atelie.ecommerce.application.service.notification.AlertDeduplicationService.P1_WINDOW,
				System.currentTimeMillis())) {
			return;
		}
		try {
			java.util.Map<String, Object> context = new java.util.HashMap<>();
			context.put("variant_id", variantId == null ? "" : variantId.toString());
			context.put("current_stock", "0");
			context.put("requested_qty", quantity == null ? "" : quantity.toString());
			context.put("reason", reason == null ? "" : reason);
			staffNotificationService.notifyStaff(
					com.atelie.ecommerce.domain.notification.model.StaffNotificationType.STOCK_NEGATIVE, context);
		} catch (Exception ignored) {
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
