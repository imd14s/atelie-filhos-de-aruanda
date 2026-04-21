package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;



/**
 * DTO para resumo consolidado de comissões do affiliate.
 */
public record AffiliateCommissionSummaryDTO(
    BigDecimal totalPending,
    BigDecimal totalAvailable,
    BigDecimal totalPaid,
    BigDecimal totalCancelled,
    Integer pendingCount,
    Integer availableCount
) {}
