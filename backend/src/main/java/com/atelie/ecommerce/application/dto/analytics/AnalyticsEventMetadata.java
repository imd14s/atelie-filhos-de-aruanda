package com.atelie.ecommerce.application.dto.analytics;

import java.math.BigDecimal;

/**
 * Metadados detalhados para eventos de analytics.
 * Substitui o Map<String, Object> genérico para tipagem segura.
 */
public record AnalyticsEventMetadata(
    String pagePath,
    String referrer,
    String label,
    BigDecimal value,
    String category
) {}
