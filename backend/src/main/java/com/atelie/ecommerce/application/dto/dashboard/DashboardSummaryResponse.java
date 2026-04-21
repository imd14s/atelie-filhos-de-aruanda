package com.atelie.ecommerce.application.dto.dashboard;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;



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
