package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "subscription_plans")
public class SubscriptionPlanEntity {

    public SubscriptionPlanEntity() {}
	


	public String getTitle() {
		return getName();
	}

	public void setTitle(String title) {
		setName(title);
	}

    @Id
    @Column(name = "id")
    private UUID id;
 
	@Column(nullable = false)
	private String type; // FIXED, CUSTOM, CUSTOMIZABLE

	@Column(name = "content_type")
	private String contentType = "PRODUCTS_ONLY"; // PRODUCTS_ONLY, COUPONS_ONLY, PRODUCTS_AND_COUPONS

	@Column(nullable = false)
	private String name;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(name = "detailed_description", columnDefinition = "TEXT")
	private String detailedDescription;

	@Column(name = "image_url")
	private String imageUrl;

	@Column(name = "base_price")
	private BigDecimal basePrice;

	@Column(name = "min_products")
	private Integer minProducts = 1;

	@Column(name = "max_products")
	private Integer maxProducts = 10;

	@Column(name = "is_coupon_pack")
	private Boolean isCouponPack = false;

	@Column(name = "coupon_bundle_count")
	private Integer couponBundleCount = 0;

	@Column(name = "coupon_discount_percentage")
	private BigDecimal couponDiscountPercentage = BigDecimal.ZERO;

	@Column(name = "coupon_validity_days")
	private Integer couponValidityDays = 0;

	@Column(nullable = false)
	private Boolean active = true;

	@org.hibernate.annotations.BatchSize(size = 20)
	@OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<SubscriptionFrequencyRuleEntity> frequencyRules = new ArrayList<>();

	@org.hibernate.annotations.BatchSize(size = 20)
	@OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<SubscriptionPlanProductEntity> products = new ArrayList<>();

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (id == null)
            id = UUID.randomUUID();
		createdAt = LocalDateTime.now();
		updatedAt = LocalDateTime.now();
		if (active == null)
			active = true;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDetailedDescription() { return detailedDescription; }
    public void setDetailedDescription(String detailedDescription) { this.detailedDescription = detailedDescription; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public Integer getMinProducts() { return minProducts; }
    public void setMinProducts(Integer minProducts) { this.minProducts = minProducts; }
    public Integer getMaxProducts() { return maxProducts; }
    public void setMaxProducts(Integer maxProducts) { this.maxProducts = maxProducts; }
    public Boolean getIsCouponPack() { return isCouponPack; }
    public void setIsCouponPack(Boolean isCouponPack) { this.isCouponPack = isCouponPack; }
    public Integer getCouponBundleCount() { return couponBundleCount; }
    public void setCouponBundleCount(Integer couponBundleCount) { this.couponBundleCount = couponBundleCount; }
    public BigDecimal getCouponDiscountPercentage() { return couponDiscountPercentage; }
    public void setCouponDiscountPercentage(BigDecimal couponDiscountPercentage) { this.couponDiscountPercentage = couponDiscountPercentage; }
    public Integer getCouponValidityDays() { return couponValidityDays; }
    public void setCouponValidityDays(Integer couponValidityDays) { this.couponValidityDays = couponValidityDays; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public List<SubscriptionFrequencyRuleEntity> getFrequencyRules() { return frequencyRules; }
    public void setFrequencyRules(List<SubscriptionFrequencyRuleEntity> frequencyRules) { this.frequencyRules = frequencyRules; }
    public List<SubscriptionPlanProductEntity> getProducts() { return products; }
    public void setProducts(List<SubscriptionPlanProductEntity> products) { this.products = products; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static class SubscriptionPlanEntityBuilder {
        private UUID id;
        private String type;
        private String contentType = "PRODUCTS_ONLY";
        private String name;
        private String description;
        private String detailedDescription;
        private String imageUrl;
        private BigDecimal basePrice;
        private Integer minProducts = 1;
        private Integer maxProducts = 10;
        private Boolean isCouponPack = false;
        private Integer couponBundleCount = 0;
        private BigDecimal couponDiscountPercentage = BigDecimal.ZERO;
        private Integer couponValidityDays = 0;
        private Boolean active = true;
        private List<SubscriptionFrequencyRuleEntity> frequencyRules = new ArrayList<>();
        private List<SubscriptionPlanProductEntity> products = new ArrayList<>();
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public SubscriptionPlanEntityBuilder id(UUID id) { this.id = id; return this; }
        public SubscriptionPlanEntityBuilder type(String type) { this.type = type; return this; }
        public SubscriptionPlanEntityBuilder contentType(String contentType) { this.contentType = contentType; return this; }
        public SubscriptionPlanEntityBuilder name(String name) { this.name = name; return this; }
        public SubscriptionPlanEntityBuilder title(String title) { this.name = title; return this; }
        public SubscriptionPlanEntityBuilder description(String description) { this.description = description; return this; }
        public SubscriptionPlanEntityBuilder detailedDescription(String detailedDescription) { this.detailedDescription = detailedDescription; return this; }
        public SubscriptionPlanEntityBuilder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }
        public SubscriptionPlanEntityBuilder basePrice(BigDecimal basePrice) { this.basePrice = basePrice; return this; }
        public SubscriptionPlanEntityBuilder minProducts(Integer minProducts) { this.minProducts = minProducts; return this; }
        public SubscriptionPlanEntityBuilder maxProducts(Integer maxProducts) { this.maxProducts = maxProducts; return this; }
        public SubscriptionPlanEntityBuilder isCouponPack(Boolean isCouponPack) { this.isCouponPack = isCouponPack; return this; }
        public SubscriptionPlanEntityBuilder couponBundleCount(Integer couponBundleCount) { this.couponBundleCount = couponBundleCount; return this; }
        public SubscriptionPlanEntityBuilder couponDiscountPercentage(BigDecimal couponDiscountPercentage) { this.couponDiscountPercentage = couponDiscountPercentage; return this; }
        public SubscriptionPlanEntityBuilder couponValidityDays(Integer couponValidityDays) { this.couponValidityDays = couponValidityDays; return this; }
        public SubscriptionPlanEntityBuilder active(Boolean active) { this.active = active; return this; }
        public SubscriptionPlanEntityBuilder frequencyRules(List<SubscriptionFrequencyRuleEntity> frequencyRules) { this.frequencyRules = frequencyRules; return this; }
        public SubscriptionPlanEntityBuilder products(List<SubscriptionPlanProductEntity> products) { this.products = products; return this; }
        public SubscriptionPlanEntityBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public SubscriptionPlanEntityBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public SubscriptionPlanEntity build() {
            SubscriptionPlanEntity entity = new SubscriptionPlanEntity();
            entity.setId(id);
            entity.setType(type);
            entity.setContentType(contentType);
            entity.setName(name);
            entity.setDescription(description);
            entity.setDetailedDescription(detailedDescription);
            entity.setImageUrl(imageUrl);
            entity.setBasePrice(basePrice);
            entity.setMinProducts(minProducts);
            entity.setMaxProducts(maxProducts);
            entity.setIsCouponPack(isCouponPack);
            entity.setCouponBundleCount(couponBundleCount);
            entity.setCouponDiscountPercentage(couponDiscountPercentage);
            entity.setCouponValidityDays(couponValidityDays);
            entity.setActive(active);
            entity.setFrequencyRules(frequencyRules);
            entity.setProducts(products);
            entity.setCreatedAt(createdAt);
            entity.setUpdatedAt(updatedAt);
            return entity;
        }
    }

    public static SubscriptionPlanEntityBuilder builder() {
        return new SubscriptionPlanEntityBuilder();
    }
}
