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

	@Column(name = "margin_percent")
	private BigDecimal marginPercent;

	@Column(name = "estimated_profit")
	private BigDecimal estimatedProfit;

	/** custo unitário do produto no momento da venda. */
	@Column(name = "unit_cost")
	private BigDecimal unitCost;

	/** forma de pagamento (CASH, PIX, CARD, OTHER). */
	@Column(name = "payment_method", length = 10)
	private String paymentMethod;

	/** impostos congelados na venda. */
	@Column(name = "tax_percent")
	private BigDecimal taxPercent;

	/** perda congelada na venda. */
	@Column(name = "loss_percent")
	private BigDecimal lossPercent;

	/** taxa de pagamento aplicada. */
	@Column(name = "payment_fee_percent")
	private BigDecimal paymentFeePercent;

	/** percentuais do canal. */
	@Column(name = "channel_percent")
	private BigDecimal channelPercent;

	/** taxas fixas do canal. */
	@Column(name = "channel_fixed")
	private BigDecimal channelFixed;

	/** custos variáveis da venda. */
	@Column(name = "variable_costs")
	private BigDecimal variableCosts;

	/** lucro real. */
	@Column(name = "profit")
	private BigDecimal profit;

	/** margem realizada. */
	@Column(name = "realized_margin")
	private BigDecimal realizedMargin;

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

	/**
	 * Lê: custo unitário do produto no momento da venda.
	 *
	 * @return valor
	 */
	public BigDecimal getUnitCost() {
		return unitCost;
	}

	/**
	 * Define: custo unitário do produto no momento da venda.
	 *
	 * @param unitCost valor
	 */
	public void setUnitCost(BigDecimal unitCost) {
		this.unitCost = unitCost;
	}

	/**
	 * Lê: forma de pagamento (CASH, PIX, CARD, OTHER).
	 *
	 * @return valor
	 */
	public String getPaymentMethod() {
		return paymentMethod;
	}

	/**
	 * Define: forma de pagamento (CASH, PIX, CARD, OTHER).
	 *
	 * @param paymentMethod valor
	 */
	public void setPaymentMethod(String paymentMethod) {
		this.paymentMethod = paymentMethod;
	}

	/**
	 * Lê: impostos congelados na venda.
	 *
	 * @return valor
	 */
	public BigDecimal getTaxPercent() {
		return taxPercent;
	}

	/**
	 * Define: impostos congelados na venda.
	 *
	 * @param taxPercent valor
	 */
	public void setTaxPercent(BigDecimal taxPercent) {
		this.taxPercent = taxPercent;
	}

	/**
	 * Lê: perda congelada na venda.
	 *
	 * @return valor
	 */
	public BigDecimal getLossPercent() {
		return lossPercent;
	}

	/**
	 * Define: perda congelada na venda.
	 *
	 * @param lossPercent valor
	 */
	public void setLossPercent(BigDecimal lossPercent) {
		this.lossPercent = lossPercent;
	}

	/**
	 * Lê: taxa de pagamento aplicada.
	 *
	 * @return valor
	 */
	public BigDecimal getPaymentFeePercent() {
		return paymentFeePercent;
	}

	/**
	 * Define: taxa de pagamento aplicada.
	 *
	 * @param paymentFeePercent valor
	 */
	public void setPaymentFeePercent(BigDecimal paymentFeePercent) {
		this.paymentFeePercent = paymentFeePercent;
	}

	/**
	 * Lê: percentuais do canal.
	 *
	 * @return valor
	 */
	public BigDecimal getChannelPercent() {
		return channelPercent;
	}

	/**
	 * Define: percentuais do canal.
	 *
	 * @param channelPercent valor
	 */
	public void setChannelPercent(BigDecimal channelPercent) {
		this.channelPercent = channelPercent;
	}

	/**
	 * Lê: taxas fixas do canal.
	 *
	 * @return valor
	 */
	public BigDecimal getChannelFixed() {
		return channelFixed;
	}

	/**
	 * Define: taxas fixas do canal.
	 *
	 * @param channelFixed valor
	 */
	public void setChannelFixed(BigDecimal channelFixed) {
		this.channelFixed = channelFixed;
	}

	/**
	 * Lê: custos variáveis da venda.
	 *
	 * @return valor
	 */
	public BigDecimal getVariableCosts() {
		return variableCosts;
	}

	/**
	 * Define: custos variáveis da venda.
	 *
	 * @param variableCosts valor
	 */
	public void setVariableCosts(BigDecimal variableCosts) {
		this.variableCosts = variableCosts;
	}

	/**
	 * Lê: lucro real.
	 *
	 * @return valor
	 */
	public BigDecimal getProfit() {
		return profit;
	}

	/**
	 * Define: lucro real.
	 *
	 * @param profit valor
	 */
	public void setProfit(BigDecimal profit) {
		this.profit = profit;
	}

	/**
	 * Lê: margem realizada.
	 *
	 * @return valor
	 */
	public BigDecimal getRealizedMargin() {
		return realizedMargin;
	}

	/**
	 * Define: margem realizada.
	 *
	 * @param realizedMargin valor
	 */
	public void setRealizedMargin(BigDecimal realizedMargin) {
		this.realizedMargin = realizedMargin;
	}
}
