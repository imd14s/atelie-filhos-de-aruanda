package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class SubscriptionFrequencyRuleResponse {

@JsonProperty("id")
private UUID identifier;
	private String frequency;
	private BigDecimal discountPercentage;
}
