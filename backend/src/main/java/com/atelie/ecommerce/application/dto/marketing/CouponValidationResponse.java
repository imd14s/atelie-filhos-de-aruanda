package com.atelie.ecommerce.application.dto.marketing;

import java.math.BigDecimal;



public record CouponValidationResponse(
    boolean valid,
    String message,
    CouponResponseDTO coupon,
    BigDecimal discountAmount,
    BigDecimal finalTotal
) {}
