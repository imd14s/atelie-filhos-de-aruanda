package com.atelie.ecommerce.domain.affiliate.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * AffiliateCoupon entity representing the relationship between a Affiliate and a Coupon.
 * 
 * <p>This entity links a affiliate to a unique discount coupon that they can share
 * with their audience. The coupon provides a discount to customers and tracks
 * sales for commission calculation.</p>
 * 
 * <p>Business Rules:</p>
 * <ul>
 *   <li>Each affiliate can have only one active coupon</li>
 *   <li>Discount percentage must be between 0% and 5% (maximum allowed)</li>
 *   <li>Affiliate must be APPROVED to have an active coupon</li>
 * </ul>
 * 
 * @param id Unique identifier for the affiliate coupon link
 * @param affiliateId Reference to the affiliate
 * @param couponId Reference to the coupon entity
 * @param discountPercentage The discount percentage offered (max 5%)
 * @param createdAt Record creation timestamp
 * @param updatedAt Record last update timestamp
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AffiliateCoupon {

    private UUID id;
    private UUID affiliateId;
    private UUID couponId;
    private BigDecimal discountPercentage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Maximum allowed discount percentage for affiliate coupons.
     */
    public static final BigDecimal MAX_DISCOUNT_PERCENTAGE = new BigDecimal("5.00");

    /**
     * Validates if the discount percentage is within acceptable bounds.
     * 
     * @param percentage The discount percentage to validate
     * @return true if the percentage is between 0 and 5 (inclusive)
     */
    public static boolean isValidDiscountPercentage(BigDecimal percentage) {
        if (percentage == null) {
            return false;
        }
        return percentage.compareTo(BigDecimal.ZERO) >= 0 
            && percentage.compareTo(MAX_DISCOUNT_PERCENTAGE) <= 0;
    }

    /**
     * Checks if the discount percentage exceeds the maximum allowed.
     * 
     * @param percentage The discount percentage to check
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
}
