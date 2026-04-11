package com.atelie.ecommerce.application.dto.creator;

import java.math.BigDecimal;

/**
 * DTO para métricas do dashboard do creator.
 * Utilizado para retornar métricas consolidadas do creator.
 */
public record CreatorMetricsDTO(
    BigDecimal totalSales,
    BigDecimal totalCommissions,
    BigDecimal pendingCommissions,
    BigDecimal availableCommissions,
    BigDecimal paidCommissions,
    Integer totalOrders,
    Integer totalCouponsUsed,
    BigDecimal conversionRate
) {}
