package com.atelie.ecommerce.application.dto.creator;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO para aprovação de creator com configuração.
 * Utilizado pelo admin para aprovar um creator definindo comissão e cupom.
 */
public record CreatorApprovalRequest(
    UUID creatorId,
    BigDecimal commissionRate,
    BigDecimal couponDiscountPercentage,
    String couponCode
) {}
