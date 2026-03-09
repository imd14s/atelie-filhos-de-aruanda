package com.atelie.ecommerce.api.analytics.dto;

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
