package com.atelie.ecommerce.infrastructure.persistence.finance.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Entidade JPA para fichas técnicas de precificação.
 */
@Entity
@Table(name = "pricing_recipes")
public class PricingRecipeEntity {

	@Id
	@Column(name = "id")
	private UUID recipeId;

	@Column(name = "name", nullable = false, length = 160)
	private String name;

	@Column(name = "product_variant_id")
	private UUID productVariantId;

	@Column(name = "margin_percent", nullable = false, precision = 5, scale = 4)
	private BigDecimal marginPercent;

	@Column(name = "labor_cost", nullable = false, precision = 12, scale = 2)
	private BigDecimal laborCost;

	@Column(name = "fixed_cost", nullable = false, precision = 12, scale = 2)
	private BigDecimal fixedCost;

	@Column(name = "packaging_cost", nullable = false, precision = 12, scale = 2)
	private BigDecimal packagingCost;

	@Column(name = "site_cost", nullable = false, precision = 12, scale = 2)
	private BigDecimal siteCost;

	@Column(name = "tax_percent", nullable = false, precision = 5, scale = 4)
	private BigDecimal taxPercent;

	@Column(name = "platform_fee_percent", nullable = false, precision = 5, scale = 4)
	private BigDecimal platformFeePercent;

	@Column(name = "loss_percent", nullable = false, precision = 5, scale = 4)
	private BigDecimal lossPercent;

	@Column(name = "notes", length = 500)
	private String notes;

	@OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
	private List<PricingRecipeItemEntity> items = new ArrayList<>();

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
		if (recipeId == null) {
			recipeId = UUID.randomUUID();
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

	public UUID getRecipeId() {
		return recipeId;
	}

	public void setRecipeId(UUID recipeId) {
		this.recipeId = recipeId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public UUID getProductVariantId() {
		return productVariantId;
	}

	public void setProductVariantId(UUID productVariantId) {
		this.productVariantId = productVariantId;
	}

	public BigDecimal getMarginPercent() {
		return marginPercent;
	}

	public void setMarginPercent(BigDecimal marginPercent) {
		this.marginPercent = marginPercent;
	}

	public BigDecimal getLaborCost() {
		return laborCost;
	}

	public void setLaborCost(BigDecimal laborCost) {
		this.laborCost = laborCost;
	}

	public BigDecimal getFixedCost() {
		return fixedCost;
	}

	public void setFixedCost(BigDecimal fixedCost) {
		this.fixedCost = fixedCost;
	}

	public BigDecimal getPackagingCost() {
		return packagingCost;
	}

	public void setPackagingCost(BigDecimal packagingCost) {
		this.packagingCost = packagingCost;
	}

	public BigDecimal getSiteCost() {
		return siteCost;
	}

	public void setSiteCost(BigDecimal siteCost) {
		this.siteCost = siteCost;
	}

	public BigDecimal getTaxPercent() {
		return taxPercent;
	}

	public void setTaxPercent(BigDecimal taxPercent) {
		this.taxPercent = taxPercent;
	}

	public BigDecimal getPlatformFeePercent() {
		return platformFeePercent;
	}

	public void setPlatformFeePercent(BigDecimal platformFeePercent) {
		this.platformFeePercent = platformFeePercent;
	}

	public BigDecimal getLossPercent() {
		return lossPercent;
	}

	public void setLossPercent(BigDecimal lossPercent) {
		this.lossPercent = lossPercent;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public List<PricingRecipeItemEntity> getItems() {
		return items;
	}

	public void setItems(List<PricingRecipeItemEntity> items) {
		this.items = items;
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
