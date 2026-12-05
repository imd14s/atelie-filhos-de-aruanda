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
 * Entidade JPA para insumos utilizados nas fichas de precificação.
 */
@Entity
@Table(name = "supplies")
public class SupplyEntity {

	@Id
	@Column(name = "id")
	private UUID supplyId;

	@Column(name = "name", nullable = false, unique = true, length = 120)
	private String name;

	@Column(name = "package_quantity", nullable = false, precision = 12, scale = 3)
	private BigDecimal packageQuantity;

	@Column(name = "unit", nullable = false, length = 20)
	private String unit;

	@Column(name = "package_price", nullable = false, precision = 12, scale = 2)
	private BigDecimal packagePrice;

	@Column(name = "active", nullable = false)
	private Boolean active = true;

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
		if (supplyId == null) {
			supplyId = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = currentTime;
		}
		updatedAt = currentTime;
		if (active == null) {
			active = true;
		}
	}

	/**
	 * Atualiza o timestamp de modificação antes da gravação.
	 */
	@PreUpdate
	protected void onUpdate() {
		updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
	}

	public UUID getSupplyId() {
		return supplyId;
	}

	public void setSupplyId(UUID supplyId) {
		this.supplyId = supplyId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public BigDecimal getPackageQuantity() {
		return packageQuantity;
	}

	public void setPackageQuantity(BigDecimal packageQuantity) {
		this.packageQuantity = packageQuantity;
	}

	public String getUnit() {
		return unit;
	}

	public void setUnit(String unit) {
		this.unit = unit;
	}

	public BigDecimal getPackagePrice() {
		return packagePrice;
	}

	public void setPackagePrice(BigDecimal packagePrice) {
		this.packagePrice = packagePrice;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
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
