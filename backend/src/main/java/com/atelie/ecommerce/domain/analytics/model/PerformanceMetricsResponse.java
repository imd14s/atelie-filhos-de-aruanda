package com.atelie.ecommerce.domain.analytics.model;

import java.math.BigDecimal;

public record PerformanceMetricsResponse(
        long totalRequests,
        long errorCount4xx,
        long errorCount5xx,
        BigDecimal errorRate,
        BigDecimal avgResponseTimeMs,
        long uptime
) {}