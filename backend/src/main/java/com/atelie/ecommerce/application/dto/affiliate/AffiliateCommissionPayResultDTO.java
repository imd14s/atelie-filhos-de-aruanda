package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO para resultado de pagamento de comissão individual.
 * Retorna os dados da comissão após transição para PAID.
 */
public record AffiliateCommissionPayResultDTO(UUID commissionId, UUID affiliateId, BigDecimal value,
    LocalDateTime paidAt) {
}
