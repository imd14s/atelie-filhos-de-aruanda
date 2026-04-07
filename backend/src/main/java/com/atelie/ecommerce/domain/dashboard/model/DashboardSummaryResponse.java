package com.atelie.ecommerce.domain.dashboard.model;

import java.math.BigDecimal;

public record DashboardSummaryResponse(
    long totalProducts,
    BigDecimal totalSales,
    long pendingOrders,
    int lowStockAlerts
) {}