package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;
import java.util.UUID;



/**
 * DTO para aprovação de affiliate com configuração.
 * Utilizado pelo admin para aprovar um affiliate definindo comissão e cupom.
 */
public record AffiliateApprovalRequest(
    UUID affiliateId,
    BigDecimal commissionRate,
    BigDecimal couponDiscountPercentage,
    String couponCode
) {}
