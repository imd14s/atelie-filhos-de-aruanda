package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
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
public class UserSubscriptionResponse {

@JsonProperty("id")
private UUID identifier;
	private UUID planId;
	private String planName;
	private String frequency;
	private String status;
	private BigDecimal totalPrice;
	private LocalDateTime nextBillingAt;
	private LocalDateTime lastBillingAt;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
	private List<UserSubscriptionItemResponse> items;
}
