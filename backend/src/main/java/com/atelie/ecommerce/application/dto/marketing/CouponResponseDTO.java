package com.atelie.ecommerce.application.dto.marketing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;



public record CouponResponseDTO(
    UUID id,
    String code,
    String description,
    String discountType,
    BigDecimal discountValue,
    BigDecimal minPurchaseAmount,
    LocalDateTime validFrom,
    LocalDateTime expiresAt,
    boolean active,
    Integer usageLimit,
    Integer usageCount,
    Integer usageLimitPerUser,
    Boolean isPublic,
    Boolean requiresSubscription
) {}
