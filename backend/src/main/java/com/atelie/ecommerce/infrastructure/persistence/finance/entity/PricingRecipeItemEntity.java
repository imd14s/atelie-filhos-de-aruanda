package com.atelie.ecommerce.infrastructure.persistence.finance.entity;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * Entidade JPA para os insumos componentes de uma ficha de precificação.
 */
@Entity
@Table(name = "pricing_recipe_items")
public class PricingRecipeItemEntity {

	@Id
	@Column(name = "id")
	private UUID itemId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recipe_id", nullable = false)
	private PricingRecipeEntity recipe;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "supply_id", nullable = false)
	private SupplyEntity supply;

	@Column(name = "quantity", nullable = false, precision = 12, scale = 3)
	private BigDecimal quantity;

	/**
	 * Garante identificador antes da persistência.
	 */
	@PrePersist
	protected void onCreate() {
		if (itemId == null) {
			itemId = UUID.randomUUID();
		}
	}

	public UUID getItemId() {
		return itemId;
	}

	public void setItemId(UUID itemId) {
		this.itemId = itemId;
	}

	public PricingRecipeEntity getRecipe() {
		return recipe;
	}

	public void setRecipe(PricingRecipeEntity recipe) {
		this.recipe = recipe;
	}

	public SupplyEntity getSupply() {
		return supply;
	}

	public void setSupply(SupplyEntity supply) {
		this.supply = supply;
	}

	public BigDecimal getQuantity() {
		return quantity;
	}

	public void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}
}
