package com.atelie.ecommerce.domain.analytics.model;

import java.math.BigDecimal;

public record ProductPerformanceResponse(
        String productName,
        long views,
        long sales,
        BigDecimal revenue,
        BigDecimal conversionRate
) {}