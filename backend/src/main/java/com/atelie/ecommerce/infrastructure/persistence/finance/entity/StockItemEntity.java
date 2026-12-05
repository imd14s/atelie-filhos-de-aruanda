package com.atelie.ecommerce.infrastructure.persistence.finance.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Entidade JPA para itens avulsos de estoque fora do catálogo do site.
 */
@Entity
@Table(name = "stock_items")
public class StockItemEntity {

	@Id
	@Column(name = "id")
	private UUID stockItemId;

	@Column(name = "name", nullable = false, unique = true, length = 160)
	private String name;

	@Column(name = "unit", nullable = false, length = 20)
	private String unit;

	@Column(name = "quantity", nullable = false, precision = 12, scale = 3)
	private BigDecimal quantity;

	@Column(name = "minimum_quantity", nullable = false, precision = 12, scale = 3)
	private BigDecimal minimumQuantity;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	/**
	 * Inicializa identificador e timestamps antes da inserção.
	 */
	@PrePersist
	protected void onCreate() {
		OffsetDateTime currentTime = OffsetDateTime.now(ZoneOffset.UTC);
		if (stockItemId == null) {
			stockItemId = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = currentTime;
		}
		updatedAt = currentTime;
		if (quantity == null) {
			quantity = BigDecimal.ZERO;
		}
		if (minimumQuantity == null) {
			minimumQuantity = BigDecimal.ZERO;
		}
	}

	/**
	 * Atualiza o timestamp de modificação antes da gravação.
	 */
	@PreUpdate
	protected void onUpdate() {
		updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
	}

	public UUID getStockItemId() {
		return stockItemId;
	}

	public void setStockItemId(UUID stockItemId) {
		this.stockItemId = stockItemId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getUnit() {
		return unit;
	}

	public void setUnit(String unit) {
		this.unit = unit;
	}

	public BigDecimal getQuantity() {
		return quantity;
	}

	public void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}

	public BigDecimal getMinimumQuantity() {
		return minimumQuantity;
	}

	public void setMinimumQuantity(BigDecimal minimumQuantity) {
		this.minimumQuantity = minimumQuantity;
	}

	public OffsetDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(OffsetDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public OffsetDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(OffsetDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
}
