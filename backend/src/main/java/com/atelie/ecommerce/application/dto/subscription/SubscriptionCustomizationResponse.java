package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SubscriptionCustomizationResponse {

	@JsonProperty("id")
	private UUID id;
	private UUID userId;
	private UUID templateId;
	private UUID planId;
	private List<UUID> selectedProductIds;
	private String frequency;
	private Integer quantity;
	private BigDecimal calculatedTotal;
	private BigDecimal basePrice;
	private BigDecimal discountAmount;
	private BigDecimal shippingCost;
	private String status;
	private String notes;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	private String planName;
	private String planImageUrl;
	private Integer minProducts;
	private Integer maxProducts;
	private List<String> availableFrequencies;

	public SubscriptionCustomizationResponse() {
	}

	public static SubscriptionCustomizationResponse builder() {
		return new SubscriptionCustomizationResponse();
	}

	public SubscriptionCustomizationResponse build() {
		return this;
	}

	public UUID getId() {
		return id;
	}

	public SubscriptionCustomizationResponse id(UUID id) {
		this.id = id;
		return this;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getUserId() {
		return userId;
	}

	public SubscriptionCustomizationResponse userId(UUID userId) {
		this.userId = userId;
		return this;
	}

	public void setUserId(UUID userId) {
		this.userId = userId;
	}

	public UUID getTemplateId() {
		return templateId;
	}

	public SubscriptionCustomizationResponse templateId(UUID templateId) {
		this.templateId = templateId;
		return this;
	}

	public void setTemplateId(UUID templateId) {
		this.templateId = templateId;
	}

	public UUID getPlanId() {
		return planId;
	}

	public SubscriptionCustomizationResponse planId(UUID planId) {
		this.planId = planId;
		return this;
	}

	public void setPlanId(UUID planId) {
		this.planId = planId;
	}

	public List<UUID> getSelectedProductIds() {
		return selectedProductIds;
	}

	public SubscriptionCustomizationResponse selectedProductIds(List<UUID> selectedProductIds) {
		this.selectedProductIds = selectedProductIds;
		return this;
	}

	public void setSelectedProductIds(List<UUID> selectedProductIds) {
		this.selectedProductIds = selectedProductIds;
	}

	public String getFrequency() {
		return frequency;
	}

	public SubscriptionCustomizationResponse frequency(String frequency) {
		this.frequency = frequency;
		return this;
	}

	public void setFrequency(String frequency) {
		this.frequency = frequency;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public SubscriptionCustomizationResponse quantity(Integer quantity) {
		this.quantity = quantity;
		return this;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public BigDecimal getCalculatedTotal() {
		return calculatedTotal;
	}

	public SubscriptionCustomizationResponse calculatedTotal(BigDecimal calculatedTotal) {
		this.calculatedTotal = calculatedTotal;
		return this;
	}

	public void setCalculatedTotal(BigDecimal calculatedTotal) {
		this.calculatedTotal = calculatedTotal;
	}

	public BigDecimal getBasePrice() {
		return basePrice;
	}

	public SubscriptionCustomizationResponse basePrice(BigDecimal basePrice) {
		this.basePrice = basePrice;
		return this;
	}

	public void setBasePrice(BigDecimal basePrice) {
		this.basePrice = basePrice;
	}

	public BigDecimal getDiscountAmount() {
		return discountAmount;
	}

	public SubscriptionCustomizationResponse discountAmount(BigDecimal discountAmount) {
		this.discountAmount = discountAmount;
		return this;
	}

	public void setDiscountAmount(BigDecimal discountAmount) {
		this.discountAmount = discountAmount;
	}

	public BigDecimal getShippingCost() {
		return shippingCost;
	}

	public SubscriptionCustomizationResponse shippingCost(BigDecimal shippingCost) {
		this.shippingCost = shippingCost;
		return this;
	}

	public void setShippingCost(BigDecimal shippingCost) {
		this.shippingCost = shippingCost;
	}

	public String getStatus() {
		return status;
	}

	public SubscriptionCustomizationResponse status(String status) {
		this.status = status;
		return this;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getNotes() {
		return notes;
	}

	public SubscriptionCustomizationResponse notes(String notes) {
		this.notes = notes;
		return this;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public SubscriptionCustomizationResponse createdAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
		return this;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public SubscriptionCustomizationResponse updatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
		return this;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public String getPlanName() {
		return planName;
	}

	public SubscriptionCustomizationResponse planName(String planName) {
		this.planName = planName;
		return this;
	}

	public void setPlanName(String planName) {
		this.planName = planName;
	}

	public String getPlanImageUrl() {
		return planImageUrl;
	}

	public SubscriptionCustomizationResponse planImageUrl(String planImageUrl) {
		this.planImageUrl = planImageUrl;
		return this;
	}

	public void setPlanImageUrl(String planImageUrl) {
		this.planImageUrl = planImageUrl;
	}

	public Integer getMinProducts() {
		return minProducts;
	}

	public SubscriptionCustomizationResponse minProducts(Integer minProducts) {
		this.minProducts = minProducts;
		return this;
	}

	public void setMinProducts(Integer minProducts) {
		this.minProducts = minProducts;
	}

	public Integer getMaxProducts() {
		return maxProducts;
	}

	public SubscriptionCustomizationResponse maxProducts(Integer maxProducts) {
		this.maxProducts = maxProducts;
		return this;
	}

	public void setMaxProducts(Integer maxProducts) {
		this.maxProducts = maxProducts;
	}

	public List<String> getAvailableFrequencies() {
		return availableFrequencies;
	}

	public SubscriptionCustomizationResponse availableFrequencies(List<String> availableFrequencies) {
		this.availableFrequencies = availableFrequencies;
		return this;
	}

	public void setAvailableFrequencies(List<String> availableFrequencies) {
		this.availableFrequencies = availableFrequencies;
	}
}
