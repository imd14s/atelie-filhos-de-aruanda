package com.atelie.ecommerce.domain.marketing.model.vo;

import java.math.BigDecimal;

import com.atelie.ecommerce.domain.marketing.model.Coupon;

public record CouponValidationResult(
    boolean valid,
    String message,
    Coupon coupon,
    BigDecimal discountAmount
) {
    public static CouponValidationResult invalid(String message) {
        return new CouponValidationResult(false, message, null, BigDecimal.ZERO);
    }
    
    public static CouponValidationResult valid(Coupon coupon, BigDecimal discountAmount) {
        return new CouponValidationResult(true, "Cupom válido.", coupon, discountAmount);
    }
}
