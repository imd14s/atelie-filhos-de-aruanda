package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;

/**
 * DTO para métricas do dashboard do affiliate.
 * Utilizado para retornar métricas consolidadas do affiliate.
 */
public record AffiliateMetricsDTO(
    BigDecimal totalSales,
    BigDecimal totalCommissions,
    BigDecimal pendingCommissions,
    BigDecimal availableCommissions,
    BigDecimal paidCommissions,
    Integer totalOrders,
    Integer totalCouponsUsed,
    BigDecimal conversionRate
) {}
