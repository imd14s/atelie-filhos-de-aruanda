package com.atelie.ecommerce.infrastructure.persistence.finance.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Entidade JPA de venda manual.
 *
 * <p>
 * A origem é carregada com {@code EAGER} porque é uma tabela pequena e o nome
 * do canal é sempre exibido junto com a venda. Isso evita consultas extras e
 * mantém o mapeamento simples.
 * </p>
 */
@Entity
@Table(name = "manual_sales")
public class ManualSaleEntity {

	@Id
	@Column(name = "id")
	private UUID saleId;

	@Column(name = "sale_date", nullable = false)
	private LocalDate saleDate;

	@Column(name = "quantity", nullable = false)
	private Integer quantity;

	@Column(name = "variant_id")
	private UUID variantId;

	@Column(name = "product_title", nullable = false, length = 200)
	private String productTitle;

	@Column(name = "product_sku", length = 100)
	private String productSku;

	@Column(name = "variant_label", length = 200)
	private String variantLabel;

	@Column(name = "product_image_url", length = 500)
	private String productImageUrl;

	@Column(name = "unit_price", nullable = false)
	private BigDecimal unitPrice;

	@Column(name = "gross_value", nullable = false)
	private BigDecimal grossValue;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "origin_id", nullable = false)
	private SalesOriginEntity origin;

	@Column(name = "margin_percent", nullable = false)
	private BigDecimal marginPercent;

	@Column(name = "estimated_profit", nullable = false)
	private BigDecimal estimatedProfit;

	@Column(name = "affects_stock", nullable = false)
	private Boolean affectsStock = true;

	@Column(name = "stock_applied", nullable = false)
	private Boolean stockApplied = false;

	@Column(name = "notes", length = 500)
	private String notes;

	@Column(name = "created_by", length = 64)
	private String createdBy;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	/**
	 * Preenche identificador e datas antes da primeira gravação.
	 */
	@PrePersist
	protected void onCreate() {
		LocalDateTime currentTime = LocalDateTime.now();
		if (saleId == null) {
			saleId = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = currentTime;
		}
		updatedAt = currentTime;
		if (affectsStock == null) {
			affectsStock = true;
		}
		if (stockApplied == null) {
			stockApplied = false;
		}
	}

	/**
	 * Atualiza a data de modificação antes de cada gravação.
	 */
	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

	public UUID getSaleId() {
		return saleId;
	}

	public void setSaleId(UUID saleId) {
		this.saleId = saleId;
	}

	public LocalDate getSaleDate() {
		return saleDate;
	}

	public void setSaleDate(LocalDate saleDate) {
		this.saleDate = saleDate;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public UUID getVariantId() {
		return variantId;
	}

	public void setVariantId(UUID variantId) {
		this.variantId = variantId;
	}

	public String getProductTitle() {
		return productTitle;
	}

	public void setProductTitle(String productTitle) {
		this.productTitle = productTitle;
	}

	public String getProductSku() {
		return productSku;
	}

	public void setProductSku(String productSku) {
		this.productSku = productSku;
	}

	public String getVariantLabel() {
		return variantLabel;
	}

	public void setVariantLabel(String variantLabel) {
		this.variantLabel = variantLabel;
	}

	public String getProductImageUrl() {
		return productImageUrl;
	}

	public void setProductImageUrl(String productImageUrl) {
		this.productImageUrl = productImageUrl;
	}

	public BigDecimal getUnitPrice() {
		return unitPrice;
	}

	public void setUnitPrice(BigDecimal unitPrice) {
		this.unitPrice = unitPrice;
	}

	public BigDecimal getGrossValue() {
		return grossValue;
	}

	public void setGrossValue(BigDecimal grossValue) {
		this.grossValue = grossValue;
	}

	public SalesOriginEntity getOrigin() {
		return origin;
	}

	public void setOrigin(SalesOriginEntity origin) {
		this.origin = origin;
	}

	public BigDecimal getMarginPercent() {
		return marginPercent;
	}

	public void setMarginPercent(BigDecimal marginPercent) {
		this.marginPercent = marginPercent;
	}

	public BigDecimal getEstimatedProfit() {
		return estimatedProfit;
	}

	public void setEstimatedProfit(BigDecimal estimatedProfit) {
		this.estimatedProfit = estimatedProfit;
	}

	public Boolean getAffectsStock() {
		return affectsStock;
	}

	public void setAffectsStock(Boolean affectsStock) {
		this.affectsStock = affectsStock;
	}

	public Boolean getStockApplied() {
		return stockApplied;
	}

	public void setStockApplied(Boolean stockApplied) {
		this.stockApplied = stockApplied;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
}
