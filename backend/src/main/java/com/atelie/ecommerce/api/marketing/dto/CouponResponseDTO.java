package com.atelie.ecommerce.api.marketing.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record CouponResponseDTO(
    UUID id,
    String code,
    String description,
    String discountType, // PERCENTAGE, FIXED
    BigDecimal discountValue,
    BigDecimal minPurchaseAmount,
    LocalDateTime expiresAt,
    boolean active,
    Integer usageLimit,
    Integer usageCount
) {}
