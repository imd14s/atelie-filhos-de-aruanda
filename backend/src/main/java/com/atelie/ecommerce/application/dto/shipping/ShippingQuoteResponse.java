package com.atelie.ecommerce.application.dto.shipping;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Resposta de cotação de frete consolidada. Refatorada para tipagem forte e
 * conformidade CamelCase no Ateliê na Fase 12-B.
 */
public class ShippingQuoteResponse {

	private String provider;
	private boolean eligible;
	private boolean freeShippingApplied;
	private BigDecimal shippingCost;
	private BigDecimal freeShippingThreshold;
	private List<ShippingOptionResponse> options = new ArrayList<>();
	private String quoteId;

	public ShippingQuoteResponse() {
	}

	public ShippingQuoteResponse(String provider, boolean eligible, boolean freeShippingApplied,
			BigDecimal shippingCost, BigDecimal freeShippingThreshold, List<ShippingOptionResponse> options) {
		this.provider = provider;
		this.eligible = eligible;
		this.freeShippingApplied = freeShippingApplied;
		this.shippingCost = shippingCost;
		this.freeShippingThreshold = freeShippingThreshold;
		this.options = options != null ? options : new ArrayList<>();
	}

	public String getProvider() {
		return provider;
	}

	public void setProvider(String provider) {
		this.provider = provider;
	}

	public boolean isEligible() {
		return eligible;
	}

	public void setEligible(boolean eligible) {
		this.eligible = eligible;
	}

	public boolean isFreeShippingApplied() {
		return freeShippingApplied;
	}

	public void setFreeShippingApplied(boolean freeShippingApplied) {
		this.freeShippingApplied = freeShippingApplied;
	}

	public BigDecimal getShippingCost() {
		return shippingCost;
	}

	public void setShippingCost(BigDecimal shippingCost) {
		this.shippingCost = shippingCost;
	}

	public BigDecimal getFreeShippingThreshold() {
		return freeShippingThreshold;
	}

	public void setFreeShippingThreshold(BigDecimal freeShippingThreshold) {
		this.freeShippingThreshold = freeShippingThreshold;
	}

	public List<ShippingOptionResponse> getOptions() {
		return options;
	}

	public void setOptions(List<ShippingOptionResponse> options) {
		this.options = options;
	}

	public String getQuoteId() {
		return quoteId;
	}

	public void setQuoteId(String quoteId) {
		this.quoteId = quoteId;
	}

	public static ShippingQuoteResponseBuilder builder() {
		return new ShippingQuoteResponseBuilder();
	}

	public static class ShippingQuoteResponseBuilder {
		private String provider;
		private boolean eligible;
		private boolean freeShippingApplied;
		private BigDecimal shippingCost;
		private BigDecimal freeShippingThreshold;
		private List<ShippingOptionResponse> options = new ArrayList<>();
		private String quoteId;

		public ShippingQuoteResponseBuilder provider(String provider) {
			this.provider = provider;
			return this;
		}

		public ShippingQuoteResponseBuilder eligible(boolean eligible) {
			this.eligible = eligible;
			return this;
		}

		public ShippingQuoteResponseBuilder freeShippingApplied(boolean freeShippingApplied) {
			this.freeShippingApplied = freeShippingApplied;
			return this;
		}

		public ShippingQuoteResponseBuilder shippingCost(BigDecimal shippingCost) {
			this.shippingCost = shippingCost;
			return this;
		}

		public ShippingQuoteResponseBuilder freeShippingThreshold(BigDecimal freeShippingThreshold) {
			this.freeShippingThreshold = freeShippingThreshold;
			return this;
		}

		public ShippingQuoteResponseBuilder options(List<ShippingOptionResponse> options) {
			this.options = options;
			return this;
		}

		public ShippingQuoteResponseBuilder quoteId(String quoteId) {
			this.quoteId = quoteId;
			return this;
		}

		public ShippingQuoteResponse build() {
			ShippingQuoteResponse response = new ShippingQuoteResponse(provider, eligible, freeShippingApplied, shippingCost,
					freeShippingThreshold, options);
			response.setQuoteId(quoteId);
			return response;
		}
	}
}
