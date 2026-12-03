package com.atelie.ecommerce.infrastructure.persistence.finance.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import com.atelie.ecommerce.domain.finance.model.StockMovementType;

/**
 * Entidade JPA para movimentações de entrada, saída e ajuste de itens avulsos.
 */
@Entity
@Table(name = "stock_movements")
public class StockMovementEntity {

	@Id
	@Column(name = "id")
	private UUID movementId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "stock_item_id", nullable = false)
	private StockItemEntity stockItem;

	@Enumerated(EnumType.STRING)
	@Column(name = "movement_type", nullable = false, length = 20)
	private StockMovementType movementType;

	@Column(name = "quantity", nullable = false, precision = 12, scale = 3)
	private BigDecimal quantity;

	@Column(name = "reason", nullable = false, length = 200)
	private String reason;

	@Column(name = "reference_id", length = 100)
	private String referenceId;

	@Column(name = "created_by", length = 64)
	private String createdBy;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	/**
	 * Inicializa identificador e data antes da inserção.
	 */
	@PrePersist
	protected void onCreate() {
		if (movementId == null) {
			movementId = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = OffsetDateTime.now(ZoneOffset.UTC);
		}
	}

	public UUID getMovementId() {
		return movementId;
	}

	public void setMovementId(UUID movementId) {
		this.movementId = movementId;
	}

	public StockItemEntity getStockItem() {
		return stockItem;
	}

	public void setStockItem(StockItemEntity stockItem) {
		this.stockItem = stockItem;
	}

	public StockMovementType getMovementType() {
		return movementType;
	}

	public void setMovementType(StockMovementType movementType) {
		this.movementType = movementType;
	}

	public BigDecimal getQuantity() {
		return quantity;
	}

	public void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}

	public String getReason() {
		return reason;
	}

	public void setReason(String reason) {
		this.reason = reason;
	}

	public String getReferenceId() {
		return referenceId;
	}

	public void setReferenceId(String referenceId) {
		this.referenceId = referenceId;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	public OffsetDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(OffsetDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
