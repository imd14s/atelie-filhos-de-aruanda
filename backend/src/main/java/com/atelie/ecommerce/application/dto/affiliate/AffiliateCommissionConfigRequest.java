package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;



/**
 * DTO para configuração de comissão do affiliate.
 * Utilizado pelo admin para alterar taxa de comissão.
 */
public record AffiliateCommissionConfigRequest(
    BigDecimal commissionRate
) {}
