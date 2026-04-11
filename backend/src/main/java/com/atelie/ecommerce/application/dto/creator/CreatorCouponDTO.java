package com.atelie.ecommerce.application.dto.creator;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO para dados do cupom do creator.
 * Utilizado para retornar informações sobre cupom associado ao creator.
 */
public record CreatorCouponDTO(
    UUID id,
    UUID creatorId,
    String code,
    BigDecimal discountPercentage,
    Boolean active,
    Integer usageCount,
    Integer usageLimit
) {}
