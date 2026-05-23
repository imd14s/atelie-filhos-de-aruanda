package com.atelie.ecommerce.application.dto.shipping;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para representação profissional de uma opção de frete. Padronizado em
 * CamelCase para integração com o Ateliê. O contrato com o frontend usa o campo
 * {@code name} (e não {@code title}) para o nome exibível do serviço de frete.
 */
public class ShippingOptionResponse {

	@JsonProperty("id")
	private String identifier;
	private String name;
	private BigDecimal price;
	private Integer deliveryTime;
	private boolean freeShipping;
	private String providerCode;

	public ShippingOptionResponse() {
	}

	public ShippingOptionResponse(String identifier, String name, BigDecimal price, Integer deliveryTime,
			boolean freeShipping, String providerCode) {
		this.identifier = identifier;
		this.name = name;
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

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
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
		private String name;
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

		public ShippingOptionResponseBuilder name(String name) {
			this.name = name;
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
			return new ShippingOptionResponse(identifier, name, price, deliveryTime, freeShipping, providerCode);
		}
	}
}
