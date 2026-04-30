package com.atelie.ecommerce.domain.affiliate.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * AffiliateCoupon entity representing the relationship between a Affiliate and
 * a Coupon.
 *
 * <p>
 * This entity links a affiliate to a unique discount coupon that they can share
 * with their audience. The coupon provides a discount to customers and tracks
 * sales for commission calculation.
 *
 * <p>
 * Business Rules:
 *
 * <ul>
 * <li>Each affiliate can have only one active coupon
 * <li>Discount percentage must be between 0% and 5% (maximum allowed)
 * <li>Affiliate must be APPROVED to have an active coupon
 * </ul>
 *
 * @param id
 *            Unique identifier for the affiliate coupon link
 * @param affiliateId
 *            Reference to the affiliate
 * @param couponId
 *            Reference to the coupon entity
 * @param discountPercentage
 *            The discount percentage offered (max 5%)
 * @param createdAt
 *            Record creation timestamp
 * @param updatedAt
 *            Record last update timestamp
 */
public class AffiliateCoupon {

    private UUID id;
    private UUID affiliateId;
    private UUID couponId;
    private BigDecimal discountPercentage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public AffiliateCoupon() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getAffiliateId() { return affiliateId; }
    public void setAffiliateId(UUID affiliateId) { this.affiliateId = affiliateId; }
    public UUID getCouponId() { return couponId; }
    public void setCouponId(UUID couponId) { this.couponId = couponId; }
    public BigDecimal getDiscountPercentage() { return discountPercentage; }
    public void setDiscountPercentage(BigDecimal discountPercentage) { this.discountPercentage = discountPercentage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static AffiliateCouponBuilder builder() { return new AffiliateCouponBuilder(); }

    public static class AffiliateCouponBuilder {
        private UUID id;
        private UUID affiliateId;
        private UUID couponId;
        private BigDecimal discountPercentage;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public AffiliateCouponBuilder id(UUID id) { this.id = id; return this; }
        public AffiliateCouponBuilder affiliateId(UUID affiliateId) { this.affiliateId = affiliateId; return this; }
        public AffiliateCouponBuilder couponId(UUID couponId) { this.couponId = couponId; return this; }
        public AffiliateCouponBuilder discountPercentage(BigDecimal discountPercentage) { this.discountPercentage = discountPercentage; return this; }
        public AffiliateCouponBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public AffiliateCouponBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public AffiliateCoupon build() {
            AffiliateCoupon coupon = new AffiliateCoupon();
            coupon.setId(id);
            coupon.setAffiliateId(affiliateId);
            coupon.setCouponId(couponId);
            coupon.setDiscountPercentage(discountPercentage);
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
	 *            The discount percentage to validate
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
	 *            The discount percentage to check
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
		return "AffiliateCoupon{id=" + id + ", affiliateId=" + affiliateId + ", couponId=" + couponId
				+ ", discountPercentage=" + discountPercentage + "}";
	}
}
