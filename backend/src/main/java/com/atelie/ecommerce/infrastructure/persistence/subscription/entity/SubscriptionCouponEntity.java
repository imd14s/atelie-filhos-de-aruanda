package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "subscription_coupons")
public class SubscriptionCouponEntity {
    public SubscriptionCouponEntity() {}

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID subscriptionCouponId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "subscription_id", nullable = false)
	private SubscriptionEntity subscription;

	@Column(nullable = false, unique = true)
	private String code;

	@Column(name = "discount_percentage")
	private BigDecimal discountPercentage = BigDecimal.ZERO;

	@Column(name = "discount_fixed")
	private BigDecimal discountFixed = BigDecimal.ZERO;

	@Column(name = "validity_days")
	private Integer validityDays = 30;

	@Column(name = "expires_at")
	private LocalDateTime expiresAt;

	@Column(name = "usage_count")
	private Integer usageCount = 0;

	@Column(name = "max_usage_count")
	private Integer maxUsageCount = 1;

	@Column(nullable = false)
	private Boolean active = true;

	@Column(name = "used_at")
	private LocalDateTime usedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public UUID getSubscriptionCouponId() { return subscriptionCouponId; }
    public void setSubscriptionCouponId(UUID subscriptionCouponId) { this.subscriptionCouponId = subscriptionCouponId; }
    public SubscriptionEntity getSubscription() { return subscription; }
    public void setSubscription(SubscriptionEntity subscription) { this.subscription = subscription; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public BigDecimal getDiscountPercentage() { return discountPercentage; }
    public void setDiscountPercentage(BigDecimal discountPercentage) { this.discountPercentage = discountPercentage; }
    public BigDecimal getDiscountFixed() { return discountFixed; }
    public void setDiscountFixed(BigDecimal discountFixed) { this.discountFixed = discountFixed; }
    public Integer getValidityDays() { return validityDays; }
    public void setValidityDays(Integer validityDays) { this.validityDays = validityDays; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public Integer getUsageCount() { return usageCount; }
    public void setUsageCount(Integer usageCount) { this.usageCount = usageCount; }
    public Integer getMaxUsageCount() { return maxUsageCount; }
    public void setMaxUsageCount(Integer maxUsageCount) { this.maxUsageCount = maxUsageCount; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public LocalDateTime getUsedAt() { return usedAt; }
    public void setUsedAt(LocalDateTime usedAt) { this.usedAt = usedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public static SubscriptionCouponEntityBuilder builder() { return new SubscriptionCouponEntityBuilder(); }

    public static class SubscriptionCouponEntityBuilder {
        private UUID subscriptionCouponId; private SubscriptionEntity subscription; private String code; private BigDecimal discountPercentage = BigDecimal.ZERO; private BigDecimal discountFixed = BigDecimal.ZERO; private Integer validityDays = 30; private LocalDateTime expiresAt; private Integer usageCount = 0; private Integer maxUsageCount = 1; private Boolean active = true; private LocalDateTime usedAt; private LocalDateTime createdAt;

        public SubscriptionCouponEntityBuilder subscriptionCouponId(UUID subscriptionCouponId) { this.subscriptionCouponId = subscriptionCouponId; return this; }
        public SubscriptionCouponEntityBuilder subscription(SubscriptionEntity subscription) { this.subscription = subscription; return this; }
        public SubscriptionCouponEntityBuilder code(String code) { this.code = code; return this; }
        public SubscriptionCouponEntityBuilder discountPercentage(BigDecimal discountPercentage) { this.discountPercentage = discountPercentage; return this; }
        public SubscriptionCouponEntityBuilder discountFixed(BigDecimal discountFixed) { this.discountFixed = discountFixed; return this; }
        public SubscriptionCouponEntityBuilder validityDays(Integer validityDays) { this.validityDays = validityDays; return this; }
        public SubscriptionCouponEntityBuilder expiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; return this; }
        public SubscriptionCouponEntityBuilder usageCount(Integer usageCount) { this.usageCount = usageCount; return this; }
        public SubscriptionCouponEntityBuilder maxUsageCount(Integer maxUsageCount) { this.maxUsageCount = maxUsageCount; return this; }
        public SubscriptionCouponEntityBuilder active(Boolean active) { this.active = active; return this; }
        public SubscriptionCouponEntityBuilder usedAt(LocalDateTime usedAt) { this.usedAt = usedAt; return this; }
        public SubscriptionCouponEntityBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public SubscriptionCouponEntity build() {
            SubscriptionCouponEntity entity = new SubscriptionCouponEntity();
            entity.setSubscriptionCouponId(subscriptionCouponId);
            entity.setSubscription(subscription);
            entity.setCode(code);
            entity.setDiscountPercentage(discountPercentage);
            entity.setDiscountFixed(discountFixed);
            entity.setValidityDays(validityDays);
            entity.setExpiresAt(expiresAt);
            entity.setUsageCount(usageCount);
            entity.setMaxUsageCount(maxUsageCount);
            entity.setActive(active);
            entity.setUsedAt(usedAt);
            entity.setCreatedAt(createdAt);
            return entity;
        }
    }

    @PrePersist
    protected void onCreate() {
        if (subscriptionCouponId == null)
            subscriptionCouponId = UUID.randomUUID();
		createdAt = LocalDateTime.now();
		if (active == null)
			active = true;
		if (usageCount == null)
			usageCount = 0;
		if (validityDays != null && validityDays > 0 && expiresAt == null) {
			expiresAt = createdAt.plusDays(validityDays);
		}
	}

	public boolean isValid() {
		if (!active)
			return false;
		if (maxUsageCount != null && usageCount >= maxUsageCount)
			return false;
		if (expiresAt != null && LocalDateTime.now().isAfter(expiresAt))
			return false;
		return true;
	}

	public void markAsUsed() {
		this.usageCount = (this.usageCount == null ? 0 : this.usageCount) + 1;
		this.usedAt = LocalDateTime.now();
	}
}
