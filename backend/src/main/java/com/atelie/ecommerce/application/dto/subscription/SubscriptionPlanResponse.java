package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public class SubscriptionPlanResponse {

	@JsonProperty("id")
	private UUID identifier;
	private String type;
	private String name;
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
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public SubscriptionPlanResponse() {
	}

	public SubscriptionPlanResponse(UUID identifier, String type, String name, String description,
			String detailedDescription, String imageUrl, BigDecimal basePrice, Integer minProducts, Integer maxProducts,
			Boolean isCouponPack, Integer couponBundleCount, BigDecimal couponDiscountPercentage,
			Integer couponValidityDays, Boolean active, List<SubscriptionFrequencyRuleResponse> frequencyRules,
			List<SubscriptionPlanProductResponse> products, LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.identifier = identifier;
		this.type = type;
		this.name = name;
		this.description = description;
		this.detailedDescription = detailedDescription;
		this.imageUrl = imageUrl;
		this.basePrice = basePrice;
		this.minProducts = minProducts;
		this.maxProducts = maxProducts;
		this.isCouponPack = isCouponPack;
		this.couponBundleCount = couponBundleCount;
		this.couponDiscountPercentage = couponDiscountPercentage;
		this.couponValidityDays = couponValidityDays;
		this.active = active;
		this.frequencyRules = frequencyRules;
		this.products = products;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getIdentifier() {
		return identifier;
	}

	public void setIdentifier(UUID identifier) {
		this.identifier = identifier;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getDetailedDescription() {
		return detailedDescription;
	}

	public void setDetailedDescription(String detailedDescription) {
		this.detailedDescription = detailedDescription;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public void setImageUrl(String imageUrl) {
		this.imageUrl = imageUrl;
	}

	public BigDecimal getBasePrice() {
		return basePrice;
	}

	public void setBasePrice(BigDecimal basePrice) {
		this.basePrice = basePrice;
	}

	public Integer getMinProducts() {
		return minProducts;
	}

	public void setMinProducts(Integer minProducts) {
		this.minProducts = minProducts;
	}

	public Integer getMaxProducts() {
		return maxProducts;
	}

	public void setMaxProducts(Integer maxProducts) {
		this.maxProducts = maxProducts;
	}

	public Boolean getIsCouponPack() {
		return isCouponPack;
	}

	public void setIsCouponPack(Boolean isCouponPack) {
		this.isCouponPack = isCouponPack;
	}

	public Integer getCouponBundleCount() {
		return couponBundleCount;
	}

	public void setCouponBundleCount(Integer couponBundleCount) {
		this.couponBundleCount = couponBundleCount;
	}

	public BigDecimal getCouponDiscountPercentage() {
		return couponDiscountPercentage;
	}

	public void setCouponDiscountPercentage(BigDecimal couponDiscountPercentage) {
		this.couponDiscountPercentage = couponDiscountPercentage;
	}

	public Integer getCouponValidityDays() {
		return couponValidityDays;
	}

	public void setCouponValidityDays(Integer couponValidityDays) {
		this.couponValidityDays = couponValidityDays;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
	}

	public List<SubscriptionFrequencyRuleResponse> getFrequencyRules() {
		return frequencyRules;
	}

	public void setFrequencyRules(List<SubscriptionFrequencyRuleResponse> frequencyRules) {
		this.frequencyRules = frequencyRules;
	}

	public List<SubscriptionPlanProductResponse> getProducts() {
		return products;
	}

	public void setProducts(List<SubscriptionPlanProductResponse> products) {
		this.products = products;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public static SubscriptionPlanResponseBuilder builder() {
		return new SubscriptionPlanResponseBuilder();
	}

	public static class SubscriptionPlanResponseBuilder {
		private UUID identifier;
		private String type;
		private String name;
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
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public SubscriptionPlanResponseBuilder identifier(UUID identifier) {
			this.identifier = identifier;
			return this;
		}

		public SubscriptionPlanResponseBuilder type(String type) {
			this.type = type;
			return this;
		}

		public SubscriptionPlanResponseBuilder name(String name) {
			this.name = name;
			return this;
		}

		public SubscriptionPlanResponseBuilder description(String description) {
			this.description = description;
			return this;
		}

		public SubscriptionPlanResponseBuilder detailedDescription(String detailedDescription) {
			this.detailedDescription = detailedDescription;
			return this;
		}

		public SubscriptionPlanResponseBuilder imageUrl(String imageUrl) {
			this.imageUrl = imageUrl;
			return this;
		}

		public SubscriptionPlanResponseBuilder basePrice(BigDecimal basePrice) {
			this.basePrice = basePrice;
			return this;
		}

		public SubscriptionPlanResponseBuilder minProducts(Integer minProducts) {
			this.minProducts = minProducts;
			return this;
		}

		public SubscriptionPlanResponseBuilder maxProducts(Integer maxProducts) {
			this.maxProducts = maxProducts;
			return this;
		}

		public SubscriptionPlanResponseBuilder isCouponPack(Boolean isCouponPack) {
			this.isCouponPack = isCouponPack;
			return this;
		}

		public SubscriptionPlanResponseBuilder couponBundleCount(Integer couponBundleCount) {
			this.couponBundleCount = couponBundleCount;
			return this;
		}

		public SubscriptionPlanResponseBuilder couponDiscountPercentage(BigDecimal couponDiscountPercentage) {
			this.couponDiscountPercentage = couponDiscountPercentage;
			return this;
		}

		public SubscriptionPlanResponseBuilder couponValidityDays(Integer couponValidityDays) {
			this.couponValidityDays = couponValidityDays;
			return this;
		}

		public SubscriptionPlanResponseBuilder active(Boolean active) {
			this.active = active;
			return this;
		}

		public SubscriptionPlanResponseBuilder frequencyRules(List<SubscriptionFrequencyRuleResponse> frequencyRules) {
			this.frequencyRules = frequencyRules;
			return this;
		}

		public SubscriptionPlanResponseBuilder products(List<SubscriptionPlanProductResponse> products) {
			this.products = products;
			return this;
		}

		public SubscriptionPlanResponseBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public SubscriptionPlanResponseBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public SubscriptionPlanResponse build() {
			return new SubscriptionPlanResponse(identifier, type, name, description, detailedDescription, imageUrl,
					basePrice, minProducts, maxProducts, isCouponPack, couponBundleCount, couponDiscountPercentage,
					couponValidityDays, active, frequencyRules, products, createdAt, updatedAt);
		}
	}
}
