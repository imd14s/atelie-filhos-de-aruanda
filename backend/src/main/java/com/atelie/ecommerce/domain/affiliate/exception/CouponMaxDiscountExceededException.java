package com.atelie.ecommerce.domain.affiliate.exception;

import com.atelie.ecommerce.domain.exception.BusinessException;

import java.math.BigDecimal;

/**
 * Exception thrown when the coupon discount percentage exceeds the maximum allowed.
 * 
 * <p>Affiliate coupons have a maximum discount percentage limit (5%).
 * This exception is thrown when attempting to create or update a coupon
 * with a discount percentage that exceeds this limit.</p>
 * 
 * @param requestedDiscount The discount percentage that was requested
 * @param maxAllowed The maximum allowed discount percentage
 */
public class CouponMaxDiscountExceededException extends BusinessException {

    public CouponMaxDiscountExceededException(BigDecimal requestedDiscount, BigDecimal maxAllowed) {
        super("Discount percentage " + requestedDiscount + "% exceeds maximum allowed " + maxAllowed + "%");
    }

    public CouponMaxDiscountExceededException(BigDecimal requestedDiscount) {
        super("Discount percentage " + requestedDiscount + "% exceeds maximum allowed 5%");
    }
}
