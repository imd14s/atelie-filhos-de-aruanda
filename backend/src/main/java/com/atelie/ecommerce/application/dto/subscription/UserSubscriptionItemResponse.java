package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSubscriptionItemResponse {

@JsonProperty("id")
private UUID identifier;
	private UUID productId;
	private UUID productVariantId;
	private String productName;
	private Integer quantity;
	private BigDecimal unitPrice;
}
