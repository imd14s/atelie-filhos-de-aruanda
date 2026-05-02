package com.atelie.ecommerce.application.dto.subscription;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public class SubscriptionPlanRequest {
	private String name;
	private String type;
	private String description;
	private String detailedDescription;
	private BigDecimal basePrice;
	private Integer minProducts;
	private Integer maxProducts;
	private Boolean isCouponPack;
	private Integer couponBundleCount;
	private BigDecimal couponDiscountPercentage;
	private Integer couponValidityDays;
	private Boolean active;
	private List<FrequencyRuleRequest> frequencyRules;
	private List<ProductRequest> products;

	public SubscriptionPlanRequest() {
	}

	public SubscriptionPlanRequest(String name, String type, String description, String detailedDescription,
			BigDecimal basePrice, Integer minProducts, Integer maxProducts, Boolean isCouponPack,
			Integer couponBundleCount, BigDecimal couponDiscountPercentage, Integer couponValidityDays, Boolean active,
			List<FrequencyRuleRequest> frequencyRules, List<ProductRequest> products) {
		this.name = name;
		this.type = type;
		this.description = description;
		this.detailedDescription = detailedDescription;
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
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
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

	public List<FrequencyRuleRequest> getFrequencyRules() {
		return frequencyRules;
	}

	public void setFrequencyRules(List<FrequencyRuleRequest> frequencyRules) {
		this.frequencyRules = frequencyRules;
	}

	public List<ProductRequest> getProducts() {
		return products;
	}

	public void setProducts(List<ProductRequest> products) {
		this.products = products;
	}

	public static SubscriptionPlanRequestBuilder builder() {
		return new SubscriptionPlanRequestBuilder();
	}

	public static class SubscriptionPlanRequestBuilder {
		private String name;
		private String type;
		private String description;
		private String detailedDescription;
		private BigDecimal basePrice;
		private Integer minProducts;
		private Integer maxProducts;
		private Boolean isCouponPack;
		private Integer couponBundleCount;
		private BigDecimal couponDiscountPercentage;
		private Integer couponValidityDays;
		private Boolean active;
		private List<FrequencyRuleRequest> frequencyRules;
		private List<ProductRequest> products;

		public SubscriptionPlanRequestBuilder name(String name) {
			this.name = name;
			return this;
		}

		public SubscriptionPlanRequestBuilder type(String type) {
			this.type = type;
			return this;
		}

		public SubscriptionPlanRequestBuilder description(String description) {
			this.description = description;
			return this;
		}

		public SubscriptionPlanRequestBuilder detailedDescription(String detailedDescription) {
			this.detailedDescription = detailedDescription;
			return this;
		}

		public SubscriptionPlanRequestBuilder basePrice(BigDecimal basePrice) {
			this.basePrice = basePrice;
			return this;
		}

		public SubscriptionPlanRequestBuilder minProducts(Integer minProducts) {
			this.minProducts = minProducts;
			return this;
		}

		public SubscriptionPlanRequestBuilder maxProducts(Integer maxProducts) {
			this.maxProducts = maxProducts;
			return this;
		}

		public SubscriptionPlanRequestBuilder isCouponPack(Boolean isCouponPack) {
			this.isCouponPack = isCouponPack;
			return this;
		}

		public SubscriptionPlanRequestBuilder couponBundleCount(Integer couponBundleCount) {
			this.couponBundleCount = couponBundleCount;
			return this;
		}

		public SubscriptionPlanRequestBuilder couponDiscountPercentage(BigDecimal couponDiscountPercentage) {
			this.couponDiscountPercentage = couponDiscountPercentage;
			return this;
		}

		public SubscriptionPlanRequestBuilder couponValidityDays(Integer couponValidityDays) {
			this.couponValidityDays = couponValidityDays;
			return this;
		}

		public SubscriptionPlanRequestBuilder active(Boolean active) {
			this.active = active;
			return this;
		}

		public SubscriptionPlanRequestBuilder frequencyRules(List<FrequencyRuleRequest> frequencyRules) {
			this.frequencyRules = frequencyRules;
			return this;
		}

		public SubscriptionPlanRequestBuilder products(List<ProductRequest> products) {
			this.products = products;
			return this;
		}

		public SubscriptionPlanRequest build() {
			return new SubscriptionPlanRequest(name, type, description, detailedDescription, basePrice, minProducts,
					maxProducts, isCouponPack, couponBundleCount, couponDiscountPercentage, couponValidityDays, active,
					frequencyRules, products);
		}
	}

	public static class FrequencyRuleRequest {
		private String frequency;
		private BigDecimal discountPercentage;

		public FrequencyRuleRequest() {
		}

		public FrequencyRuleRequest(String frequency, BigDecimal discountPercentage) {
			this.frequency = frequency;
			this.discountPercentage = discountPercentage;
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

		public static FrequencyRuleRequestBuilder builder() {
			return new FrequencyRuleRequestBuilder();
		}

		public static class FrequencyRuleRequestBuilder {
			private String frequency;
			private BigDecimal discountPercentage;

			public FrequencyRuleRequestBuilder frequency(String frequency) {
				this.frequency = frequency;
				return this;
			}

			public FrequencyRuleRequestBuilder discountPercentage(BigDecimal discountPercentage) {
				this.discountPercentage = discountPercentage;
				return this;
			}

			public FrequencyRuleRequest build() {
				return new FrequencyRuleRequest(frequency, discountPercentage);
			}
		}
	}

	public static class ProductRequest {
		private UUID productId;
		private Integer quantity;

		public ProductRequest() {
		}

		public ProductRequest(UUID productId, Integer quantity) {
			this.productId = productId;
			this.quantity = quantity;
		}

		public UUID getProductId() {
			return productId;
		}

		public void setProductId(UUID productId) {
			this.productId = productId;
		}

		public Integer getQuantity() {
			return quantity;
		}

		public void setQuantity(Integer quantity) {
			this.quantity = quantity;
		}

		public static ProductRequestBuilder builder() {
			return new ProductRequestBuilder();
		}

		public static class ProductRequestBuilder {
			private UUID productId;
			private Integer quantity;

			public ProductRequestBuilder productId(UUID productId) {
				this.productId = productId;
				return this;
			}

			public ProductRequestBuilder quantity(Integer quantity) {
				this.quantity = quantity;
				return this;
			}

			public ProductRequest build() {
				return new ProductRequest(productId, quantity);
			}
		}
	}
}
