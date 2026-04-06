package com.atelie.ecommerce.domain.analytics.model;

import java.math.BigDecimal;

public record RetentionMetricsResponse(
        long newUsers,
        long returningUsers,
        BigDecimal retentionRate,
        BigDecimal avgOrdersPerUser,
        BigDecimal customerLifetimeValue
) {}