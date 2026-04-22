package com.atelie.ecommerce.application.service.admin.dto;


import java.math.BigDecimal;
/**
 * Data record for consolidated administrative dashboard statistics.
 * Used to transfer metrics from application services to the API layer.
 */
public record AdminSummaryData(
    BigDecimal totalSales,
    long pendingOrders,
    long activeTenants,
    long totalUsers
) {
    public static AdminSummaryData ofData(BigDecimal totalSales, long pendingOrders, long activeTenants, long totalUsers) {
        return new AdminSummaryData(totalSales, pendingOrders, activeTenants, totalUsers);
    }
}
