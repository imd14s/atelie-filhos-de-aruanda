package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@Builder
public class SubscriptionPlanResponse {

@JsonProperty("id")
private UUID identifier;
	private String type;
	private String title;
	private String description;
	private String detailedDescription;
	private String imageUrl;
	private BigDecimal basePrice;
	private Integer minProducts;
	private Integer maxProducts;
	private Boolean isCouponPack;
	private Integer couponBundleCount;
	private BigDecimal couponDiscountPercentage;
	private Integer couponValidityDays;
	private Boolean active;
	private List<SubscriptionFrequencyRuleResponse> frequencyRules;
	private List<SubscriptionPlanProductResponse> products;
	private java.time.LocalDateTime createdAt;
	private java.time.LocalDateTime updatedAt;
}
