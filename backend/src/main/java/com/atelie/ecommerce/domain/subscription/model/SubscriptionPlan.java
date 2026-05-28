package com.atelie.ecommerce.domain.subscription.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class SubscriptionPlan {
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

	public SubscriptionPlan() {
	}

	public SubscriptionPlan(UUID id, String name, String type, String description, String detailedDescription,
			String imageUrl, BigDecimal basePrice, Integer minProducts, Integer maxProducts, Boolean isCouponPack,
			Integer couponBundleCount, BigDecimal couponDiscountPercentage, Integer couponValidityDays, Boolean active,
			List<SubscriptionFrequencyRule> frequencyRules, List<SubscriptionPlanProduct> products,
			LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id;
		this.name = name;
		this.type = type;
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

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getTitle() {
		return name;
	}

	public void setTitle(String title) {
		this.name = title;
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

	public List<SubscriptionFrequencyRule> getFrequencyRules() {
		return frequencyRules;
	}

	public void setFrequencyRules(List<SubscriptionFrequencyRule> frequencyRules) {
		this.frequencyRules = frequencyRules;
	}

	public List<SubscriptionPlanProduct> getProducts() {
		return products;
	}

	public void setProducts(List<SubscriptionPlanProduct> products) {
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

	public static SubscriptionPlanBuilder builder() {
		return new SubscriptionPlanBuilder();
	}

	public static class SubscriptionPlanBuilder {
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

		public SubscriptionPlanBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public SubscriptionPlanBuilder name(String name) {
			this.name = name;
			return this;
		}

		public SubscriptionPlanBuilder title(String title) {
			this.name = title;
			return this;
		}

		public SubscriptionPlanBuilder type(String type) {
			this.type = type;
			return this;
		}

		public SubscriptionPlanBuilder description(String description) {
			this.description = description;
			return this;
		}

		public SubscriptionPlanBuilder detailedDescription(String detailedDescription) {
			this.detailedDescription = detailedDescription;
			return this;
		}

		public SubscriptionPlanBuilder imageUrl(String imageUrl) {
			this.imageUrl = imageUrl;
			return this;
		}

		public SubscriptionPlanBuilder basePrice(BigDecimal basePrice) {
			this.basePrice = basePrice;
			return this;
		}

		public SubscriptionPlanBuilder minProducts(Integer minProducts) {
			this.minProducts = minProducts;
			return this;
		}

		public SubscriptionPlanBuilder maxProducts(Integer maxProducts) {
			this.maxProducts = maxProducts;
			return this;
		}

		public SubscriptionPlanBuilder isCouponPack(Boolean isCouponPack) {
			this.isCouponPack = isCouponPack;
			return this;
		}

		public SubscriptionPlanBuilder couponBundleCount(Integer couponBundleCount) {
			this.couponBundleCount = couponBundleCount;
			return this;
		}

		public SubscriptionPlanBuilder couponDiscountPercentage(BigDecimal couponDiscountPercentage) {
			this.couponDiscountPercentage = couponDiscountPercentage;
			return this;
		}

		public SubscriptionPlanBuilder couponValidityDays(Integer couponValidityDays) {
			this.couponValidityDays = couponValidityDays;
			return this;
		}

		public SubscriptionPlanBuilder active(Boolean active) {
			this.active = active;
			return this;
		}

		public SubscriptionPlanBuilder frequencyRules(List<SubscriptionFrequencyRule> frequencyRules) {
			this.frequencyRules = frequencyRules;
			return this;
		}

		public SubscriptionPlanBuilder products(List<SubscriptionPlanProduct> products) {
			this.products = products;
			return this;
		}

		public SubscriptionPlanBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public SubscriptionPlanBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public SubscriptionPlan build() {
			return new SubscriptionPlan(id, name, type, description, detailedDescription, imageUrl, basePrice,
					minProducts, maxProducts, isCouponPack, couponBundleCount, couponDiscountPercentage,
					couponValidityDays, active, frequencyRules, products, createdAt, updatedAt);
		}
	}

	public static class SubscriptionFrequencyRule {
		private UUID id;
		private String frequency;
		private BigDecimal discountPercentage;

		public SubscriptionFrequencyRule() {
		}

		public SubscriptionFrequencyRule(UUID id, String frequency, BigDecimal discountPercentage) {
			this.id = id;
			this.frequency = frequency;
			this.discountPercentage = discountPercentage;
		}

		public UUID getId() {
			return id;
		}

		public void setId(UUID id) {
			this.id = id;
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

		public static SubscriptionFrequencyRuleBuilder builder() {
			return new SubscriptionFrequencyRuleBuilder();
		}

		public static class SubscriptionFrequencyRuleBuilder {
			private UUID id;
			private String frequency;
			private BigDecimal discountPercentage;

			public SubscriptionFrequencyRuleBuilder id(UUID id) {
				this.id = id;
				return this;
			}

			public SubscriptionFrequencyRuleBuilder frequency(String frequency) {
				this.frequency = frequency;
				return this;
			}

			public SubscriptionFrequencyRuleBuilder discountPercentage(BigDecimal discountPercentage) {
				this.discountPercentage = discountPercentage;
				return this;
			}

			public SubscriptionFrequencyRule build() {
				return new SubscriptionFrequencyRule(id, frequency, discountPercentage);
			}
		}
	}

	public static class SubscriptionPlanProduct {
		private UUID productId;
		private UUID variantId;
		private String productName;
		private BigDecimal price;
		private Integer quantity;

		public SubscriptionPlanProduct() {
		}

		public SubscriptionPlanProduct(UUID productId, UUID variantId, String productName, BigDecimal price,
				Integer quantity) {
			this.productId = productId;
			this.variantId = variantId;
			this.productName = productName;
			this.price = price;
			this.quantity = quantity;
		}

		public UUID getProductId() {
			return productId;
		}

		public void setProductId(UUID productId) {
			this.productId = productId;
		}

		public UUID getVariantId() {
			return variantId;
		}

		public void setVariantId(UUID variantId) {
			this.variantId = variantId;
		}

		public String getProductName() {
			return productName;
		}

		public void setProductName(String productName) {
			this.productName = productName;
		}

		public BigDecimal getPrice() {
			return price;
		}

		public void setPrice(BigDecimal price) {
			this.price = price;
		}

		public Integer getQuantity() {
			return quantity;
		}

		public void setQuantity(Integer quantity) {
			this.quantity = quantity;
		}

		public static SubscriptionPlanProductBuilder builder() {
			return new SubscriptionPlanProductBuilder();
		}

		public static class SubscriptionPlanProductBuilder {
			private UUID productId;
			private UUID variantId;
			private String productName;
			private BigDecimal price;
			private Integer quantity;

			public SubscriptionPlanProductBuilder productId(UUID productId) {
				this.productId = productId;
				return this;
			}

			public SubscriptionPlanProductBuilder variantId(UUID variantId) {
				this.variantId = variantId;
				return this;
			}

			public SubscriptionPlanProductBuilder productName(String productName) {
				this.productName = productName;
				return this;
			}

			public SubscriptionPlanProductBuilder price(BigDecimal price) {
				this.price = price;
				return this;
			}

			public SubscriptionPlanProductBuilder quantity(Integer quantity) {
				this.quantity = quantity;
				return this;
			}

			public SubscriptionPlanProduct build() {
				return new SubscriptionPlanProduct(productId, variantId, productName, price, quantity);
			}
		}
	}
}
