package com.atelie.ecommerce.application.dto.creator;

import java.math.BigDecimal;

/**
 * DTO para configuração de comissão do creator.
 * Utilizado pelo admin para alterar taxa de comissão.
 */
public record CreatorCommissionConfigRequest(
    BigDecimal commissionRate
) {}
