package com.atelie.ecommerce.domain.affiliate.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * AffiliateCoupon entity representing a self-contained coupon for an Affiliate.
 *
 * <p>
 * This entity holds all coupon data directly — it does NOT depend on the
 * generic {@code coupons} table. The affiliate's code (e.g. "AXE777") is the
 * coupon code that customers use at checkout.
 *
 * <p>
 * Business Rules:
 *
 * <ul>
 * <li>Each affiliate can have only one active coupon
 * <li>Discount percentage must be between 0% and 5% (maximum allowed)
 * <li>Affiliate must be APPROVED to have an active coupon
 * <li>Coupon code is the affiliate code itself — no prefix
 * </ul>
 *
 * @param id
 * Unique identifier for the affiliate coupon
 * @param affiliateId
 * Reference to the affiliate
 * @param code
 * The coupon code (same as the affiliate code, e.g. "AXE777")
 * @param discountPercentage
 * The discount percentage offered (max 5%)
 * @param active
 * Whether the coupon is active
 * @param usedCount
 * Number of times this coupon has been used
 * @param usageLimitPerUser
 * Max uses per user (null = unlimited)
 * @param createdAt
 * Record creation timestamp
 * @param updatedAt
 * Record last update timestamp
 */
public class AffiliateCoupon {

private UUID id;
private UUID affiliateId;
private String code;
private BigDecimal discountPercentage;
private Boolean active;
private Integer usedCount;
private Integer usageLimitPerUser;
private LocalDateTime createdAt;
private LocalDateTime updatedAt;

public AffiliateCoupon() {}

/** Returns the unique identifier for this affiliate coupon. */
public UUID getId() { return id; }
/** Sets the unique identifier for this affiliate coupon. */
public void setId(UUID id) { this.id = id; }
/** Returns the affiliate ID that owns this coupon. */
public UUID getAffiliateId() { return affiliateId; }
/** Sets the affiliate ID that owns this coupon. */
public void setAffiliateId(UUID affiliateId) { this.affiliateId = affiliateId; }
/** Returns the coupon code (same as the affiliate code). */
public String getCode() { return code; }
/** Sets the coupon code (same as the affiliate code). */
public void setCode(String code) { this.code = code; }
/** Returns the discount percentage (max 5%). */
public BigDecimal getDiscountPercentage() { return discountPercentage; }
/** Sets the discount percentage (max 5%). */
public void setDiscountPercentage(BigDecimal discountPercentage) { this.discountPercentage = discountPercentage; }
/** Returns whether the coupon is active. */
public Boolean getActive() { return active; }
/** Sets whether the coupon is active. */
public void setActive(Boolean active) { this.active = active; }
/** Returns the number of times this coupon has been used. */
public Integer getUsedCount() { return usedCount; }
/** Sets the number of times this coupon has been used. */
public void setUsedCount(Integer usedCount) { this.usedCount = usedCount; }
/** Returns the per-user usage limit (null = unlimited). */
public Integer getUsageLimitPerUser() { return usageLimitPerUser; }
/** Sets the per-user usage limit (null = unlimited). */
public void setUsageLimitPerUser(Integer usageLimitPerUser) { this.usageLimitPerUser = usageLimitPerUser; }
/** Returns the creation timestamp. */
public LocalDateTime getCreatedAt() { return createdAt; }
/** Sets the creation timestamp. */
public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
/** Returns the last update timestamp. */
public LocalDateTime getUpdatedAt() { return updatedAt; }
/** Sets the last update timestamp. */
public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

public static AffiliateCouponBuilder builder() { return new AffiliateCouponBuilder(); }

public static class AffiliateCouponBuilder {
private UUID id;
private UUID affiliateId;
private String code;
private BigDecimal discountPercentage;
private Boolean active;
private Integer usedCount;
private Integer usageLimitPerUser;
private LocalDateTime createdAt;
private LocalDateTime updatedAt;

public AffiliateCouponBuilder id(UUID id) { this.id = id; return this; }
public AffiliateCouponBuilder affiliateId(UUID affiliateId) { this.affiliateId = affiliateId; return this; }
public AffiliateCouponBuilder code(String code) { this.code = code; return this; }
public AffiliateCouponBuilder discountPercentage(BigDecimal discountPercentage) { this.discountPercentage = discountPercentage; return this; }
public AffiliateCouponBuilder active(Boolean active) { this.active = active; return this; }
public AffiliateCouponBuilder usedCount(Integer usedCount) { this.usedCount = usedCount; return this; }
public AffiliateCouponBuilder usageLimitPerUser(Integer usageLimitPerUser) { this.usageLimitPerUser = usageLimitPerUser; return this; }
public AffiliateCouponBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
public AffiliateCouponBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

public AffiliateCoupon build() {
AffiliateCoupon coupon = new AffiliateCoupon();
coupon.setId(id);
coupon.setAffiliateId(affiliateId);
coupon.setCode(code);
coupon.setDiscountPercentage(discountPercentage);
coupon.setActive(active);
coupon.setUsedCount(usedCount);
coupon.setUsageLimitPerUser(usageLimitPerUser);
coupon.setCreatedAt(createdAt);
coupon.setUpdatedAt(updatedAt);
return coupon;
}
}

/** Maximum allowed discount percentage for affiliate coupons. */
public static final BigDecimal MAX_DISCOUNT_PERCENTAGE = new BigDecimal("5.00");

/**
 * Validates if the discount percentage is within acceptable bounds.
 *
 * @param percentage
 * The discount percentage to validate
 * @return true if the percentage is between 0 and 5 (inclusive)
 */
public static boolean isValidDiscountPercentage(BigDecimal percentage) {
if (percentage == null) {
return false;
}
return percentage.compareTo(BigDecimal.ZERO) >= 0 && percentage.compareTo(MAX_DISCOUNT_PERCENTAGE) <= 0;
}

/**
 * Checks if the discount percentage exceeds the maximum allowed.
 *
 * @param percentage
 * The discount percentage to check
 * @return true if the percentage exceeds 5%
 */
public static boolean exceedsMaxDiscount(BigDecimal percentage) {
return percentage != null && percentage.compareTo(MAX_DISCOUNT_PERCENTAGE) > 0;
}

/**
 * Creates a default discount percentage (5%).
 *
 * @return The default discount percentage
 */
public static BigDecimal defaultDiscountPercentage() {
return MAX_DISCOUNT_PERCENTAGE;
}

@Override
public boolean equals(Object otherObject) {
if (this == otherObject) return true;
if (otherObject == null || getClass() != otherObject.getClass()) return false;
AffiliateCoupon that = (AffiliateCoupon) otherObject;
return Objects.equals(id, that.id);
}

@Override
public int hashCode() {
return Objects.hash(id);
}

@Override
public String toString() {
return "AffiliateCoupon{id=" + id + ", affiliateId=" + affiliateId + ", code=" + code
+ ", discountPercentage=" + discountPercentage + ", active=" + active + "}";
}
}
