package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class SubscriptionPriceCalculateResponse {

	private UUID planId;
	private String planName;
	private String frequency;

	private BigDecimal basePrice;
	private BigDecimal productsPrice;
	private BigDecimal subtotal;
	private BigDecimal frequencyDiscountPercentage;
	private BigDecimal frequencyDiscountAmount;
	private BigDecimal subtotalWithDiscount;

	private Boolean adminPaysShipping;
	private BigDecimal shippingCost;
	private Boolean includeShippingInTotal;

	private BigDecimal finalPrice;

	private Boolean isValid;
	private String validationMessage;

	private LocalDateTime calculatedAt;

	public SubscriptionPriceCalculateResponse() {
	}

	public SubscriptionPriceCalculateResponse(UUID planId, String planName, String frequency, BigDecimal basePrice,
			BigDecimal productsPrice, BigDecimal subtotal, BigDecimal frequencyDiscountPercentage,
			BigDecimal frequencyDiscountAmount, BigDecimal subtotalWithDiscount, Boolean adminPaysShipping,
			BigDecimal shippingCost, Boolean includeShippingInTotal, BigDecimal finalPrice, Boolean isValid,
			String validationMessage, LocalDateTime calculatedAt) {
		this.planId = planId;
		this.planName = planName;
		this.frequency = frequency;
		this.basePrice = basePrice;
		this.productsPrice = productsPrice;
		this.subtotal = subtotal;
		this.frequencyDiscountPercentage = frequencyDiscountPercentage;
		this.frequencyDiscountAmount = frequencyDiscountAmount;
		this.subtotalWithDiscount = subtotalWithDiscount;
		this.adminPaysShipping = adminPaysShipping;
		this.shippingCost = shippingCost;
		this.includeShippingInTotal = includeShippingInTotal;
		this.finalPrice = finalPrice;
		this.isValid = isValid;
		this.validationMessage = validationMessage;
		this.calculatedAt = calculatedAt;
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

	public String getFrequency() {
		return frequency;
	}

	public void setFrequency(String frequency) {
		this.frequency = frequency;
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

	public BigDecimal getSubtotal() {
		return subtotal;
	}

	public void setSubtotal(BigDecimal subtotal) {
		this.subtotal = subtotal;
	}

	public BigDecimal getFrequencyDiscountPercentage() {
		return frequencyDiscountPercentage;
	}

	public void setFrequencyDiscountPercentage(BigDecimal frequencyDiscountPercentage) {
		this.frequencyDiscountPercentage = frequencyDiscountPercentage;
	}

	public BigDecimal getFrequencyDiscountAmount() {
		return frequencyDiscountAmount;
	}

	public void setFrequencyDiscountAmount(BigDecimal frequencyDiscountAmount) {
		this.frequencyDiscountAmount = frequencyDiscountAmount;
	}

	public BigDecimal getSubtotalWithDiscount() {
		return subtotalWithDiscount;
	}

	public void setSubtotalWithDiscount(BigDecimal subtotalWithDiscount) {
		this.subtotalWithDiscount = subtotalWithDiscount;
	}

	public Boolean getAdminPaysShipping() {
		return adminPaysShipping;
	}

	public void setAdminPaysShipping(Boolean adminPaysShipping) {
		this.adminPaysShipping = adminPaysShipping;
	}

	public BigDecimal getShippingCost() {
		return shippingCost;
	}

	public void setShippingCost(BigDecimal shippingCost) {
		this.shippingCost = shippingCost;
	}

	public Boolean getIncludeShippingInTotal() {
		return includeShippingInTotal;
	}

	public void setIncludeShippingInTotal(Boolean includeShippingInTotal) {
		this.includeShippingInTotal = includeShippingInTotal;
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

	public LocalDateTime getCalculatedAt() {
		return calculatedAt;
	}

	public void setCalculatedAt(LocalDateTime calculatedAt) {
		this.calculatedAt = calculatedAt;
	}

	public static SubscriptionPriceCalculateResponseBuilder builder() {
		return new SubscriptionPriceCalculateResponseBuilder();
	}

	public static class SubscriptionPriceCalculateResponseBuilder {
		private UUID planId;
		private String planName;
		private String frequency;
		private BigDecimal basePrice;
		private BigDecimal productsPrice;
		private BigDecimal subtotal;
		private BigDecimal frequencyDiscountPercentage;
		private BigDecimal frequencyDiscountAmount;
		private BigDecimal subtotalWithDiscount;
		private Boolean adminPaysShipping;
		private BigDecimal shippingCost;
		private Boolean includeShippingInTotal;
		private BigDecimal finalPrice;
		private Boolean isValid;
		private String validationMessage;
		private LocalDateTime calculatedAt;

		public SubscriptionPriceCalculateResponseBuilder planId(UUID planId) {
			this.planId = planId;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder planName(String planName) {
			this.planName = planName;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder frequency(String frequency) {
			this.frequency = frequency;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder basePrice(BigDecimal basePrice) {
			this.basePrice = basePrice;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder productsPrice(BigDecimal productsPrice) {
			this.productsPrice = productsPrice;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder subtotal(BigDecimal subtotal) {
			this.subtotal = subtotal;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder frequencyDiscountPercentage(
				BigDecimal frequencyDiscountPercentage) {
			this.frequencyDiscountPercentage = frequencyDiscountPercentage;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder frequencyDiscountAmount(BigDecimal frequencyDiscountAmount) {
			this.frequencyDiscountAmount = frequencyDiscountAmount;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder subtotalWithDiscount(BigDecimal subtotalWithDiscount) {
			this.subtotalWithDiscount = subtotalWithDiscount;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder adminPaysShipping(Boolean adminPaysShipping) {
			this.adminPaysShipping = adminPaysShipping;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder shippingCost(BigDecimal shippingCost) {
			this.shippingCost = shippingCost;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder includeShippingInTotal(Boolean includeShippingInTotal) {
			this.includeShippingInTotal = includeShippingInTotal;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder finalPrice(BigDecimal finalPrice) {
			this.finalPrice = finalPrice;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder isValid(Boolean isValid) {
			this.isValid = isValid;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder validationMessage(String validationMessage) {
			this.validationMessage = validationMessage;
			return this;
		}

		public SubscriptionPriceCalculateResponseBuilder calculatedAt(LocalDateTime calculatedAt) {
			this.calculatedAt = calculatedAt;
			return this;
		}

		public SubscriptionPriceCalculateResponse build() {
			return new SubscriptionPriceCalculateResponse(planId, planName, frequency, basePrice, productsPrice,
					subtotal, frequencyDiscountPercentage, frequencyDiscountAmount, subtotalWithDiscount,
					adminPaysShipping, shippingCost, includeShippingInTotal, finalPrice, isValid, validationMessage,
					calculatedAt);
		}
	}
}
