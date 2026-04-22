package com.atelie.ecommerce.domain.dashboard.model;


import java.math.BigDecimal;
public record DashboardSummaryVO(
    long totalProducts,
    BigDecimal totalSales,
    long pendingOrders,
    int lowStockAlerts
) {
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private long totalProducts;
        private BigDecimal totalSales;
        private long pendingOrders;
        private int lowStockAlerts;

        public Builder totalProducts(long totalProducts) {
            this.totalProducts = totalProducts;
            return this;
        }

        public Builder totalSales(BigDecimal totalSales) {
            this.totalSales = totalSales;
            return this;
        }

        public Builder pendingOrders(long pendingOrders) {
            this.pendingOrders = pendingOrders;
            return this;
        }

        public Builder lowStockAlerts(int lowStockAlerts) {
            this.lowStockAlerts = lowStockAlerts;
            return this;
        }

        public DashboardSummaryVO build() {
            return new DashboardSummaryVO(totalProducts, totalSales, pendingOrders, lowStockAlerts);
        }
    }
}