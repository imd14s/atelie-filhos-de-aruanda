package com.atelie.ecommerce.domain.analytics.model;

import java.math.BigDecimal;

public record PerformanceMetricsResponse(
        String period,
        long visits,
        long uniqueVisitors,
        BigDecimal bounceRate,
        BigDecimal avgSessionDuration,
        long pageViews
) {}