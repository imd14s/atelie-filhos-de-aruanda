package com.atelie.ecommerce.domain.analytics.model;

import java.math.BigDecimal;

public record RetentionMetricsResponse(
        BigDecimal totalRevenue,
        BigDecimal averageTicket,
        long totalCustomers,
        long returningCustomers,
        BigDecimal returningRate,
        BigDecimal lifetimeValue
) {}