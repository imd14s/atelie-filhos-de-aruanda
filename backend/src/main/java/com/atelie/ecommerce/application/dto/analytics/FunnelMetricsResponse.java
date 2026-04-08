package com.atelie.ecommerce.application.dto.analytics;

import java.math.BigDecimal;

/**
 * DTO para métricas do funil de conversão.
 */
public record FunnelMetricsResponse(
        long productViews,
        long cartsCreated,
        long ordersCreated,
        long ordersPaid,
        BigDecimal conversionRate
) {}
