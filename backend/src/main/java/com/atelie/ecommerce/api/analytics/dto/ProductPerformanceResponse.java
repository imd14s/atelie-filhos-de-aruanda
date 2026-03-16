package com.atelie.ecommerce.api.analytics.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO para métricas de performance individual de produtos.
 */
public record ProductPerformanceResponse(
        UUID id,
        String name,
        BigDecimal price,
        String photoUrl,
        long views,
        long cartAdds,
        long purchases,
        BigDecimal abandonmentRate,
        BigDecimal interestScore // Score baseado em permanência e tela cheia
) {}
