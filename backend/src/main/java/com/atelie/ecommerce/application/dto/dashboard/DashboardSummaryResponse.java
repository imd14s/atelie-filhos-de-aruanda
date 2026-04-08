package com.atelie.ecommerce.application.dto.dashboard;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;

/**
 * DTO para o resumo consolidado do dashboard administrativo.
 * Padronizado em CamelCase para integração profissional com o frontend.
 */
@Getter
@Builder
public class DashboardSummaryResponse {
    private final long totalProducts;
    private final BigDecimal totalSales;
    private final long pendingOrders;
    private final int lowStockAlerts;
}
