package com.atelie.ecommerce.domain.marketing.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Centralized business constants and rules for coupon + PIX discount caps.
 * <p>
 * The maximum total discount a customer can receive is 30% of the subtotal,
 * derived from additive discounts: coupon up to 25% + PIX 5%, both applied
 * on the full subtotal (the discounts are summed, not compounded).
 * Math: 0.25 + 0.05 = 0.30
 * </p>
 *
 * @return policy constants used by CouponService.validate() and OrderService defense-in-depth
 */
public final class CouponDiscountPolicy {

    private CouponDiscountPolicy() {}

    /**
     * Maximum coupon percentage value allowed at registration (PERCENTAGE type).
     */
    public static final BigDecimal MAX_COUPON_PERCENT = new BigDecimal("25");

    /**
     * Maximum fixed coupon value allowed at registration (FIXED type), in BRL.
     */
    public static final BigDecimal MAX_COUPON_FIXED_BRL = new BigDecimal("15");

    /**
     * PIX discount rate applied on the full subtotal (summed with the coupon).
     */
    public static final BigDecimal PIX_DISCOUNT_PERCENT = new BigDecimal("0.05");

    /**
     * Maximum total discount as a fraction of the subtotal (coupon + PIX combined).
     * Additive: 0.25 + 0.05 = 0.30 (30%).
     */
    public static final BigDecimal MAX_TOTAL_DISCOUNT_PERCENT = new BigDecimal("0.30");

    /**
     * Calculates the effective discount cap for a given subtotal, considering
     * whether the customer is eligible for the PIX discount.
     *
     * @param subtotal    the product subtotal (before shipping)
     * @param pixEligible true if the payment method is PIX (adds 5% to the cap, summed)
     * @return the maximum discount amount allowed, scaled to 2 decimal places
     */
    public static BigDecimal calculateEffectiveCap(BigDecimal subtotal, boolean pixEligible) {
        if (subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        if (pixEligible) {
            return subtotal.multiply(MAX_TOTAL_DISCOUNT_PERCENT)
                    .setScale(2, RoundingMode.HALF_UP);
        }
        return subtotal.multiply(MAX_COUPON_PERCENT)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    /**
     * Formats the cap percentage for user-facing error messages.
     * Returns "30%" if PIX eligible, "25%" otherwise.
     *
     * @param pixEligible whether the customer pays via PIX
     * @return formatted percentage string
     */
    public static String formatCapPercent(boolean pixEligible) {
        return pixEligible ? "30%" : "25%";
    }
}
