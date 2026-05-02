package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SubscriptionPriceCalculateRequest {

	private UUID planId;
	private String frequency;
	private List<ProductSelection> selectedProducts;

	@JsonProperty("cep")
	private String cepCode;
	private BigDecimal shippingCost;
	private Boolean includeShippingInTotal;
	private Boolean adminPaysShipping;

	public SubscriptionPriceCalculateRequest() {
	}

	public SubscriptionPriceCalculateRequest(UUID planId, String frequency, List<ProductSelection> selectedProducts,
			String cepCode, BigDecimal shippingCost, Boolean includeShippingInTotal, Boolean adminPaysShipping) {
		this.planId = planId;
		this.frequency = frequency;
		this.selectedProducts = selectedProducts;
		this.cepCode = cepCode;
		this.shippingCost = shippingCost;
		this.includeShippingInTotal = includeShippingInTotal;
		this.adminPaysShipping = adminPaysShipping;
	}

	public UUID getPlanId() {
		return planId;
	}

	public void setPlanId(UUID planId) {
		this.planId = planId;
	}

	public String getFrequency() {
		return frequency;
	}

	public void setFrequency(String frequency) {
		this.frequency = frequency;
	}

	public List<ProductSelection> getSelectedProducts() {
		return selectedProducts;
	}

	public void setSelectedProducts(List<ProductSelection> selectedProducts) {
		this.selectedProducts = selectedProducts;
	}

	public String getCepCode() {
		return cepCode;
	}

	public void setCepCode(String cepCode) {
		this.cepCode = cepCode;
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

	public Boolean getAdminPaysShipping() {
		return adminPaysShipping;
	}

	public void setAdminPaysShipping(Boolean adminPaysShipping) {
		this.adminPaysShipping = adminPaysShipping;
	}

	public static SubscriptionPriceCalculateRequestBuilder builder() {
		return new SubscriptionPriceCalculateRequestBuilder();
	}

	public static class SubscriptionPriceCalculateRequestBuilder {
		private UUID planId;
		private String frequency;
		private List<ProductSelection> selectedProducts;
		private String cepCode;
		private BigDecimal shippingCost;
		private Boolean includeShippingInTotal;
		private Boolean adminPaysShipping;

		public SubscriptionPriceCalculateRequestBuilder planId(UUID planId) {
			this.planId = planId;
			return this;
		}

		public SubscriptionPriceCalculateRequestBuilder frequency(String frequency) {
			this.frequency = frequency;
			return this;
		}

		public SubscriptionPriceCalculateRequestBuilder selectedProducts(List<ProductSelection> selectedProducts) {
			this.selectedProducts = selectedProducts;
			return this;
		}

		public SubscriptionPriceCalculateRequestBuilder cepCode(String cepCode) {
			this.cepCode = cepCode;
			return this;
		}

		public SubscriptionPriceCalculateRequestBuilder shippingCost(BigDecimal shippingCost) {
			this.shippingCost = shippingCost;
			return this;
		}

		public SubscriptionPriceCalculateRequestBuilder includeShippingInTotal(Boolean includeShippingInTotal) {
			this.includeShippingInTotal = includeShippingInTotal;
			return this;
		}

		public SubscriptionPriceCalculateRequestBuilder adminPaysShipping(Boolean adminPaysShipping) {
			this.adminPaysShipping = adminPaysShipping;
			return this;
		}

		public SubscriptionPriceCalculateRequest build() {
			return new SubscriptionPriceCalculateRequest(planId, frequency, selectedProducts, cepCode, shippingCost,
					includeShippingInTotal, adminPaysShipping);
		}
	}

	public static class ProductSelection {
		private UUID productId;
		private Integer quantity;

		public ProductSelection() {
		}

		public ProductSelection(UUID productId, Integer quantity) {
			this.productId = productId;
			this.quantity = quantity;
		}

		public UUID getProductId() {
			return productId;
		}

		public void setProductId(UUID productId) {
			this.productId = productId;
		}

		public Integer getQuantity() {
			return quantity;
		}

		public void setQuantity(Integer quantity) {
			this.quantity = quantity;
		}

		public static ProductSelectionBuilder builder() {
			return new ProductSelectionBuilder();
		}

		public static class ProductSelectionBuilder {
			private UUID productId;
			private Integer quantity;

			public ProductSelectionBuilder productId(UUID productId) {
				this.productId = productId;
				return this;
			}

			public ProductSelectionBuilder quantity(Integer quantity) {
				this.quantity = quantity;
				return this;
			}

			public ProductSelection build() {
				return new ProductSelection(productId, quantity);
			}
		}
	}
}
