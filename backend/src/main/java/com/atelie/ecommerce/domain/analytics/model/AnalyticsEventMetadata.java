package com.atelie.ecommerce.domain.analytics.model;

import java.math.BigDecimal;

public record AnalyticsEventMetadata(
    String pagePath,
    String referrer,
    String label,
    BigDecimal value,
    String category
) {}