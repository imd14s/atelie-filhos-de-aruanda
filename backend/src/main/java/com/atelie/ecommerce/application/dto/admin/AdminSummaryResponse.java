package com.atelie.ecommerce.application.dto.admin;

import java.math.BigDecimal;



/**
 * DTO para resposta consolidada do painel administrativo.
 * Substitui o uso de Map genérico para garantir integridade do contrato da API.
 */
public record AdminSummaryResponse(
    BigDecimal totalSales,
    long pendingOrders,
    long activeTenants,
    long totalUsers
) {
    public static AdminSummaryResponse ofEntity(BigDecimal totalSales, long pendingOrders, long activeTenants, long totalUsers) {
        return new AdminSummaryResponse(totalSales, pendingOrders, activeTenants, totalUsers);
    }
}
