package com.atelie.ecommerce.infrastructure.persistence.finance.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * Registro do histórico de custo de uma variante do catálogo.
 */
@Entity
@Table(name = "product_costs")
public class ProductCostEntity {

	/** Identificador. */
	@Id
	@Column(name = "id")
	private UUID costId;

	/** Variante do catálogo. */
	@Column(name = "variant_id", nullable = false)
	private UUID variantId;

	/** Tipo de custo (PRODUCTION ou RESALE). */
	@Column(name = "cost_type", nullable = false, length = 20)
	private String costType;

	/** Ficha de precificação (produção). */
	@Column(name = "recipe_id")
	private UUID recipeId;

	/** Custo de compra (revenda). */
	@Column(name = "purchase_cost")
	private BigDecimal purchaseCost;

	/** Custo unitário resolvido. */
	@Column(name = "unit_cost", nullable = false)
	private BigDecimal unitCost;

	/** Início da vigência. */
	@Column(name = "valid_from", nullable = false)
	private OffsetDateTime validFrom;

	/** Autor do registro. */
	@Column(name = "created_by", length = 64)
	private String createdBy;

	/** Gravação. */
	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	/**
	 * Preenche identificador e datas antes de gravar.
	 */
	@PrePersist
	protected void onCreate() {
		OffsetDateTime currentTime = OffsetDateTime.now();
		if (costId == null) {
			costId = UUID.randomUUID();
		}
		if (validFrom == null) {
			validFrom = currentTime;
		}
		if (createdAt == null) {
			createdAt = currentTime;
		}
	}

	/**
	 * Lê: identificador.
	 *
	 * @return valor
	 */
	public UUID getCostId() {
		return costId;
	}

	/**
	 * Define: identificador.
	 *
	 * @param costId valor
	 */
	public void setCostId(UUID costId) {
		this.costId = costId;
	}

	/**
	 * Lê: variante do catálogo.
	 *
	 * @return valor
	 */
	public UUID getVariantId() {
		return variantId;
	}

	/**
	 * Define: variante do catálogo.
	 *
	 * @param variantId valor
	 */
	public void setVariantId(UUID variantId) {
		this.variantId = variantId;
	}

	/**
	 * Lê: tipo de custo (PRODUCTION ou RESALE).
	 *
	 * @return valor
	 */
	public String getCostType() {
		return costType;
	}

	/**
	 * Define: tipo de custo (PRODUCTION ou RESALE).
	 *
	 * @param costType valor
	 */
	public void setCostType(String costType) {
		this.costType = costType;
	}

	/**
	 * Lê: ficha de precificação (produção).
	 *
	 * @return valor
	 */
	public UUID getRecipeId() {
		return recipeId;
	}

	/**
	 * Define: ficha de precificação (produção).
	 *
	 * @param recipeId valor
	 */
	public void setRecipeId(UUID recipeId) {
		this.recipeId = recipeId;
	}

	/**
	 * Lê: custo de compra (revenda).
	 *
	 * @return valor
	 */
	public BigDecimal getPurchaseCost() {
		return purchaseCost;
	}

	/**
	 * Define: custo de compra (revenda).
	 *
	 * @param purchaseCost valor
	 */
	public void setPurchaseCost(BigDecimal purchaseCost) {
		this.purchaseCost = purchaseCost;
	}

	/**
	 * Lê: custo unitário resolvido.
	 *
	 * @return valor
	 */
	public BigDecimal getUnitCost() {
		return unitCost;
	}

	/**
	 * Define: custo unitário resolvido.
	 *
	 * @param unitCost valor
	 */
	public void setUnitCost(BigDecimal unitCost) {
		this.unitCost = unitCost;
	}

	/**
	 * Lê: início da vigência.
	 *
	 * @return valor
	 */
	public OffsetDateTime getValidFrom() {
		return validFrom;
	}

	/**
	 * Define: início da vigência.
	 *
	 * @param validFrom valor
	 */
	public void setValidFrom(OffsetDateTime validFrom) {
		this.validFrom = validFrom;
	}

	/**
	 * Lê: autor do registro.
	 *
	 * @return valor
	 */
	public String getCreatedBy() {
		return createdBy;
	}

	/**
	 * Define: autor do registro.
	 *
	 * @param createdBy valor
	 */
	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	/**
	 * Lê: gravação.
	 *
	 * @return valor
	 */
	public OffsetDateTime getCreatedAt() {
		return createdAt;
	}

	/**
	 * Define: gravação.
	 *
	 * @param createdAt valor
	 */
	public void setCreatedAt(OffsetDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
