package com.atelie.ecommerce.domain.marketing.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Coupon {

	private UUID id;
	private String code;
	private CouponType type;
	private BigDecimal value;
	private LocalDateTime startDate;
	private LocalDateTime endDate;
	private Integer usageLimit;
	private Integer usageLimitPerUser;
	private BigDecimal minPurchaseValue;
	private UUID ownerId;
	private Integer usedCount;
	private Boolean active;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
	@Builder.Default
	private List<UUID> validProductIds = new ArrayList<>();
	private Boolean isPublic;
	private Boolean requiresSubscription;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public CouponType getType() { return type; }
    public void setType(CouponType type) { this.type = type; }
    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }
    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) { this.startDate = startDate; }
    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) { this.endDate = endDate; }
    public Integer getUsageLimit() { return usageLimit; }
    public void setUsageLimit(Integer usageLimit) { this.usageLimit = usageLimit; }
    public Integer getUsageLimitPerUser() { return usageLimitPerUser; }
    public void setUsageLimitPerUser(Integer usageLimitPerUser) { this.usageLimitPerUser = usageLimitPerUser; }
    public BigDecimal getMinPurchaseValue() { return minPurchaseValue; }
    public void setMinPurchaseValue(BigDecimal minPurchaseValue) { this.minPurchaseValue = minPurchaseValue; }
    public UUID getOwnerId() { return ownerId; }
    public void setOwnerId(UUID ownerId) { this.ownerId = ownerId; }
    public Integer getUsedCount() { return usedCount; }
    public void setUsedCount(Integer usedCount) { this.usedCount = usedCount; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<UUID> getValidProductIds() { return validProductIds; }
    public void setValidProductIds(List<UUID> validProductIds) { this.validProductIds = validProductIds; }
    public Boolean getIsPublic() { return isPublic; }
    public void setIsPublic(Boolean isPublic) { this.isPublic = isPublic; }
    public Boolean getRequiresSubscription() { return requiresSubscription; }
    public void setRequiresSubscription(Boolean requiresSubscription) { this.requiresSubscription = requiresSubscription; }

    public static class CouponBuilder {
        private UUID id;
        private String code;
        private CouponType type;
        private BigDecimal value;
        private LocalDateTime startDate;
        private LocalDateTime endDate;
        private Integer usageLimit;
        private Integer usageLimitPerUser;
        private BigDecimal minPurchaseValue;
        private UUID ownerId;
        private Integer usedCount;
        private Boolean active;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private List<UUID> validProductIds = new ArrayList<>();
        private Boolean isPublic;
        private Boolean requiresSubscription;

        public CouponBuilder id(UUID id) { this.id = id; return this; }
        public CouponBuilder code(String code) { this.code = code; return this; }
        public CouponBuilder type(CouponType type) { this.type = type; return this; }
        public CouponBuilder value(BigDecimal value) { this.value = value; return this; }
        public CouponBuilder startDate(LocalDateTime startDate) { this.startDate = startDate; return this; }
        public CouponBuilder endDate(LocalDateTime endDate) { this.endDate = endDate; return this; }
        public CouponBuilder usageLimit(Integer usageLimit) { this.usageLimit = usageLimit; return this; }
        public CouponBuilder usageLimitPerUser(Integer usageLimitPerUser) { this.usageLimitPerUser = usageLimitPerUser; return this; }
        public CouponBuilder minPurchaseValue(BigDecimal minPurchaseValue) { this.minPurchaseValue = minPurchaseValue; return this; }
        public CouponBuilder ownerId(UUID ownerId) { this.ownerId = ownerId; return this; }
        public CouponBuilder usedCount(Integer usedCount) { this.usedCount = usedCount; return this; }
        public CouponBuilder active(Boolean active) { this.active = active; return this; }
        public CouponBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public CouponBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public CouponBuilder validProductIds(List<UUID> validProductIds) { this.validProductIds = validProductIds; return this; }
        public CouponBuilder isPublic(Boolean isPublic) { this.isPublic = isPublic; return this; }
        public CouponBuilder requiresSubscription(Boolean requiresSubscription) { this.requiresSubscription = requiresSubscription; return this; }

        public Coupon build() {
            Coupon coupon = new Coupon();
            coupon.setId(id);
            coupon.setCode(code);
            coupon.setType(type);
            coupon.setValue(value);
            coupon.setStartDate(startDate);
            coupon.setEndDate(endDate);
            coupon.setUsageLimit(usageLimit);
            coupon.setUsageLimitPerUser(usageLimitPerUser);
            coupon.setMinPurchaseValue(minPurchaseValue);
            coupon.setOwnerId(ownerId);
            coupon.setUsedCount(usedCount);
            coupon.setActive(active);
            coupon.setCreatedAt(createdAt);
            coupon.setUpdatedAt(updatedAt);
            coupon.setValidProductIds(validProductIds);
            coupon.setIsPublic(isPublic);
            coupon.setRequiresSubscription(requiresSubscription);
            return coupon;
        }
    }

    public static CouponBuilder builder() {
        return new CouponBuilder();
    }

	public enum CouponType {
		PERCENTAGE, FIXED
	}
}
