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
 * Entidade JPA das taxas fixas da empresa usadas na precificação (linha única).
 */
@Entity
@Table(name = "pricing_settings")
public class PricingSettingsEntity {

	@Id
	@Column(name = "id")
	private UUID settingsId;

	@Column(name = "default_margin_percent", nullable = false, precision = 5, scale = 4)
	private BigDecimal defaultMarginPercent;

	@Column(name = "tax_percent", nullable = false, precision = 5, scale = 4)
	private BigDecimal taxPercent;

	@Column(name = "site_cost", nullable = false, precision = 12, scale = 2)
	private BigDecimal siteCost;

	@Column(name = "payment_fee_percent", nullable = false, precision = 5, scale = 4)
	private BigDecimal paymentFeePercent;

	@Column(name = "loss_percent", nullable = false, precision = 5, scale = 4)
	private BigDecimal lossPercent;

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
		if (settingsId == null) {
			settingsId = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = currentTime;
		}
		updatedAt = currentTime;
	}

	/**
	 * Atualiza o timestamp de modificação antes da gravação.
	 */
	@PreUpdate
	protected void onUpdate() {
		updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
	}

	public UUID getSettingsId() {
		return settingsId;
	}

	public void setSettingsId(UUID settingsId) {
		this.settingsId = settingsId;
	}

	public BigDecimal getDefaultMarginPercent() {
		return defaultMarginPercent;
	}

	public void setDefaultMarginPercent(BigDecimal defaultMarginPercent) {
		this.defaultMarginPercent = defaultMarginPercent;
	}

	public BigDecimal getTaxPercent() {
		return taxPercent;
	}

	public void setTaxPercent(BigDecimal taxPercent) {
		this.taxPercent = taxPercent;
	}

	public BigDecimal getSiteCost() {
		return siteCost;
	}

	public void setSiteCost(BigDecimal siteCost) {
		this.siteCost = siteCost;
	}

	public BigDecimal getPaymentFeePercent() {
		return paymentFeePercent;
	}

	public void setPaymentFeePercent(BigDecimal paymentFeePercent) {
		this.paymentFeePercent = paymentFeePercent;
	}

	public BigDecimal getLossPercent() {
		return lossPercent;
	}

	public void setLossPercent(BigDecimal lossPercent) {
		this.lossPercent = lossPercent;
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
