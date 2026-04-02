package com.atelie.ecommerce.api.marketing.dto;

import java.math.BigDecimal;

public record CouponValidationResponse(
    boolean valid,
    String message,
    CouponResponseDTO coupon,
    BigDecimal discountAmount,
    BigDecimal finalTotal
) {}
