package com.atelie.ecommerce.application.dto.subscription;

import java.util.UUID;

import lombok.Builder;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class SubscriptionPlanProductResponse {

@JsonProperty("id")
private UUID identifier;
	private UUID productId;
	private String productName;
	private Integer quantity;
}
