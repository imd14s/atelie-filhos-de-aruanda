package com.atelie.ecommerce.domain.analytics.model;


import java.math.BigDecimal;
public record FunnelMetricsResponse(
        long productViews,
        long cartsCreated,
        long ordersCreated,
        long ordersPaid,
        BigDecimal conversionRate
) {}