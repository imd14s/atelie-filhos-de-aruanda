package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public class SubscriptionCustomizationCalculateResponse {

	private UUID templateId;
	private UUID planId;
	private String planName;
	private String planImageUrl;
	private Integer minProducts;
	private Integer maxProducts;
	private List<String> availableFrequencies;

	private List<UUID> selectedProductIds;
	private String frequency;
	private Integer quantity;

	private BigDecimal basePrice;
	private BigDecimal productsPrice;
	private BigDecimal discountPercentage;
	private BigDecimal discountAmount;
	private BigDecimal shippingCost;
	private BigDecimal finalPrice;

	private Boolean isValid;
	private String validationMessage;

	public UUID getTemplateId() {
		return templateId;
	}

	public void setTemplateId(UUID templateId) {
		this.templateId = templateId;
	}

	public UUID getPlanId() {
		return planId;
	}

	public void setPlanId(UUID planId) {
		this.planId = planId;
	}

	public String getPlanName() {
		return planName;
	}

	public void setPlanName(String planName) {
		this.planName = planName;
	}

	public String getPlanImageUrl() {
		return planImageUrl;
	}

	public void setPlanImageUrl(String planImageUrl) {
		this.planImageUrl = planImageUrl;
	}

	public Integer getMinProducts() {
		return minProducts;
	}

	public void setMinProducts(Integer minProducts) {
		this.minProducts = minProducts;
	}

	public Integer getMaxProducts() {
		return maxProducts;
	}

	public void setMaxProducts(Integer maxProducts) {
		this.maxProducts = maxProducts;
	}

	public List<String> getAvailableFrequencies() {
		return availableFrequencies;
	}

	public void setAvailableFrequencies(List<String> availableFrequencies) {
		this.availableFrequencies = availableFrequencies;
	}

	public List<UUID> getSelectedProductIds() {
		return selectedProductIds;
	}

	public void setSelectedProductIds(List<UUID> selectedProductIds) {
		this.selectedProductIds = selectedProductIds;
	}

	public String getFrequency() {
		return frequency;
	}

	public void setFrequency(String frequency) {
		this.frequency = frequency;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public BigDecimal getBasePrice() {
		return basePrice;
	}

	public void setBasePrice(BigDecimal basePrice) {
		this.basePrice = basePrice;
	}

	public BigDecimal getProductsPrice() {
		return productsPrice;
	}

	public void setProductsPrice(BigDecimal productsPrice) {
		this.productsPrice = productsPrice;
	}

	public BigDecimal getDiscountPercentage() {
		return discountPercentage;
	}

	public void setDiscountPercentage(BigDecimal discountPercentage) {
		this.discountPercentage = discountPercentage;
	}

	public BigDecimal getDiscountAmount() {
		return discountAmount;
	}

	public void setDiscountAmount(BigDecimal discountAmount) {
		this.discountAmount = discountAmount;
	}

	public BigDecimal getShippingCost() {
		return shippingCost;
	}

	public void setShippingCost(BigDecimal shippingCost) {
		this.shippingCost = shippingCost;
	}

	public BigDecimal getFinalPrice() {
		return finalPrice;
	}

	public void setFinalPrice(BigDecimal finalPrice) {
		this.finalPrice = finalPrice;
	}

	public Boolean getIsValid() {
		return isValid;
	}

	public void setIsValid(Boolean isValid) {
		this.isValid = isValid;
	}

	public String getValidationMessage() {
		return validationMessage;
	}

	public void setValidationMessage(String validationMessage) {
		this.validationMessage = validationMessage;
	}
}
