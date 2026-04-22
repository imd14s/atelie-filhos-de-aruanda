package com.atelie.ecommerce.domain.analytics.model;


import java.math.BigDecimal;
public record ProductPerformanceResponse(
        String id,
        String name,
        BigDecimal price,
        String photoUrl,
        long views,
        long cartAdds,
        long purchases,
        BigDecimal abandonmentRate,
        BigDecimal interestScore
) {}