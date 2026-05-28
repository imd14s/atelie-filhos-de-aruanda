package com.atelie.ecommerce.application.dto.subscription;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SubscriptionPlanProductResponse {

	@JsonProperty("id")
	private UUID identifier;
	private UUID productId;
	private String productName;
	private Integer quantity;

	public SubscriptionPlanProductResponse() {
	}

	public SubscriptionPlanProductResponse(UUID identifier, UUID productId, String productName, Integer quantity) {
		this.identifier = identifier;
		this.productId = productId;
		this.productName = productName;
		this.quantity = quantity;
	}

	public UUID getIdentifier() {
		return identifier;
	}

	public void setIdentifier(UUID identifier) {
		this.identifier = identifier;
	}

	public UUID getProductId() {
		return productId;
	}

	public void setProductId(UUID productId) {
		this.productId = productId;
	}

	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productName = productName;
	}

	public Integer getQuantity() {
		return quantity;
	}

	public void setQuantity(Integer quantity) {
		this.quantity = quantity;
	}

	public static SubscriptionPlanProductResponseBuilder builder() {
		return new SubscriptionPlanProductResponseBuilder();
	}

	public static class SubscriptionPlanProductResponseBuilder {
		private UUID identifier;
		private UUID productId;
		private String productName;
		private Integer quantity;

		public SubscriptionPlanProductResponseBuilder identifier(UUID identifier) {
			this.identifier = identifier;
			return this;
		}

		public SubscriptionPlanProductResponseBuilder productId(UUID productId) {
			this.productId = productId;
			return this;
		}

		public SubscriptionPlanProductResponseBuilder productName(String productName) {
			this.productName = productName;
			return this;
		}

		public SubscriptionPlanProductResponseBuilder quantity(Integer quantity) {
			this.quantity = quantity;
			return this;
		}

		public SubscriptionPlanProductResponse build() {
			return new SubscriptionPlanProductResponse(identifier, productId, productName, quantity);
		}
	}
}
