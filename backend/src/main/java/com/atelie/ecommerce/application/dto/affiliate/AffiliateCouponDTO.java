package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;
import java.util.UUID;



/**
 * DTO para dados do cupom do affiliate.
 * Utilizado para retornar informações sobre cupom associado ao affiliate.
 */
public record AffiliateCouponDTO(
    UUID id,
    UUID affiliateId,
    String code,
    BigDecimal discountPercentage,
    Boolean active,
    Integer usageCount,
    Integer usageLimit
) {}
