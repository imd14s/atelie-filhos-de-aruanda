package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SubscriptionFrequencyRuleResponse {

	@JsonProperty("id")
	private UUID identifier;
	private String frequency;
	private BigDecimal discountPercentage;

	public SubscriptionFrequencyRuleResponse() {
	}

	public SubscriptionFrequencyRuleResponse(UUID identifier, String frequency, BigDecimal discountPercentage) {
		this.identifier = identifier;
		this.frequency = frequency;
		this.discountPercentage = discountPercentage;
	}

	public UUID getIdentifier() {
		return identifier;
	}

	public void setIdentifier(UUID identifier) {
		this.identifier = identifier;
	}

	public String getFrequency() {
		return frequency;
	}

	public void setFrequency(String frequency) {
		this.frequency = frequency;
	}

	public BigDecimal getDiscountPercentage() {
		return discountPercentage;
	}

	public void setDiscountPercentage(BigDecimal discountPercentage) {
		this.discountPercentage = discountPercentage;
	}

	public static SubscriptionFrequencyRuleResponseBuilder builder() {
		return new SubscriptionFrequencyRuleResponseBuilder();
	}

	public static class SubscriptionFrequencyRuleResponseBuilder {
		private UUID identifier;
		private String frequency;
		private BigDecimal discountPercentage;

		public SubscriptionFrequencyRuleResponseBuilder identifier(UUID identifier) {
			this.identifier = identifier;
			return this;
		}

		public SubscriptionFrequencyRuleResponseBuilder frequency(String frequency) {
			this.frequency = frequency;
			return this;
		}

		public SubscriptionFrequencyRuleResponseBuilder discountPercentage(BigDecimal discountPercentage) {
			this.discountPercentage = discountPercentage;
			return this;
		}

		public SubscriptionFrequencyRuleResponse build() {
			return new SubscriptionFrequencyRuleResponse(identifier, frequency, discountPercentage);
		}
	}
}
