package com.atelie.ecommerce.infrastructure.persistence.finance.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Entidade JPA de parâmetros financeiros globais (linha única).
 */
@Entity
@Table(name = "finance_settings")
public class FinanceSettingsEntity {

	@Id
	@Column(name = "id")
	private UUID settingsId;

	@Column(name = "site_margin_percent")
	private BigDecimal siteMarginPercent;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	/**
	 * Preenche identificador e data antes da primeira gravação.
	 */
	@PrePersist
	protected void onCreate() {
		if (settingsId == null) {
			settingsId = UUID.randomUUID();
		}
		updatedAt = LocalDateTime.now();
	}

	/**
	 * Atualiza a data de modificação antes de cada gravação.
	 */
	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

	public UUID getSettingsId() {
		return settingsId;
	}

	public void setSettingsId(UUID settingsId) {
		this.settingsId = settingsId;
	}

	public BigDecimal getSiteMarginPercent() {
		return siteMarginPercent;
	}

	public void setSiteMarginPercent(BigDecimal siteMarginPercent) {
		this.siteMarginPercent = siteMarginPercent;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
}
