package com.atelie.ecommerce.application.dto.shipping;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para representação profissional de uma opção de frete. Padronizado em
 * CamelCase para integração com o Ateliê.
 */
public class ShippingOptionResponse {

	@JsonProperty("id")
	private String identifier;
	private String title;
	private BigDecimal price;
	private Integer deliveryTime;
	private boolean freeShipping;
	private String providerCode;

	public ShippingOptionResponse() {
	}

	public ShippingOptionResponse(String identifier, String title, BigDecimal price, Integer deliveryTime,
			boolean freeShipping, String providerCode) {
		this.identifier = identifier;
		this.title = title;
		this.price = price;
		this.deliveryTime = deliveryTime;
		this.freeShipping = freeShipping;
		this.providerCode = providerCode;
	}

	public String getIdentifier() {
		return identifier;
	}

	public void setIdentifier(String identifier) {
		this.identifier = identifier;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public Integer getDeliveryTime() {
		return deliveryTime;
	}

	public void setDeliveryTime(Integer deliveryTime) {
		this.deliveryTime = deliveryTime;
	}

	public boolean isFreeShipping() {
		return freeShipping;
	}

	public void setFreeShipping(boolean freeShipping) {
		this.freeShipping = freeShipping;
	}

	public String getProviderCode() {
		return providerCode;
	}

	public void setProviderCode(String providerCode) {
		this.providerCode = providerCode;
	}

	public static ShippingOptionResponseBuilder builder() {
		return new ShippingOptionResponseBuilder();
	}

	public static class ShippingOptionResponseBuilder {
		private String identifier;
		private String title;
		private BigDecimal price;
		private Integer deliveryTime;
		private boolean freeShipping;
		private String providerCode;

		public ShippingOptionResponseBuilder identifier(String identifier) {
			this.identifier = identifier;
			return this;
		}

		@JsonProperty("id")
		public ShippingOptionResponseBuilder id(String id) {
			this.identifier = id;
			return this;
		}

		public ShippingOptionResponseBuilder title(String title) {
			this.title = title;
			return this;
		}

		public ShippingOptionResponseBuilder price(BigDecimal price) {
			this.price = price;
			return this;
		}

		public ShippingOptionResponseBuilder deliveryTime(Integer deliveryTime) {
			this.deliveryTime = deliveryTime;
			return this;
		}

		public ShippingOptionResponseBuilder freeShipping(boolean freeShipping) {
			this.freeShipping = freeShipping;
			return this;
		}

		public ShippingOptionResponseBuilder providerCode(String providerCode) {
			this.providerCode = providerCode;
			return this;
		}

		public ShippingOptionResponse build() {
			return new ShippingOptionResponse(identifier, title, price, deliveryTime, freeShipping, providerCode);
		}
	}
}
