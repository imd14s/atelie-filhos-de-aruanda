package com.atelie.ecommerce.domain.subscription.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionPlan {
	
	public static class SubscriptionPlanBuilder {
		public SubscriptionPlanBuilder title(String title) {
			this.name = title;
			return this;
		}
	}

	public String getTitle() {
		return getName();
	}

	public void setTitle(String title) {
		setName(title);
	}
 private UUID id;
	private String name;
	private String type;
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
	private List<SubscriptionFrequencyRule> frequencyRules;
	private List<SubscriptionPlanProduct> products;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

 @Data
 @Builder
 @NoArgsConstructor
 @AllArgsConstructor
 public static class SubscriptionFrequencyRule {
 private UUID id;
		private String frequency;
		private BigDecimal discountPercentage;
	}

	@Data
	@Builder
	@NoArgsConstructor
	@AllArgsConstructor
	public static class SubscriptionPlanProduct {
		private UUID productId;
		private UUID variantId;
		private String productName;
		private BigDecimal price;
		private Integer quantity;
	}

    

}
