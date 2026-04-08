package com.atelie.ecommerce.application.dto.analytics;

import java.math.BigDecimal;

/**
 * DTO para métricas de saúde financeira e retenção.
 */
public record RetentionMetricsResponse(
        BigDecimal averageTicket,
        BigDecimal totalRevenue,
        long totalCustomers,
        long returningCustomers,
        BigDecimal returningRate,
        BigDecimal lifetimeValue
) {}
