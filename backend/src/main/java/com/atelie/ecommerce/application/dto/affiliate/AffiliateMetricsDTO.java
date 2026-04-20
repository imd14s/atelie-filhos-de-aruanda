package com.atelie.ecommerce.application.dto.affiliate;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO para métricas do dashboard do affiliate.
 * Utilizado para retornar métricas consolidadas do affiliate.
 * Inclui campos de identity do affiliate para display no frontend.
 */
public record AffiliateMetricsDTO(
    String affiliateId,
    String affiliateName,
    String affiliateEmail,
    String status,
    String lastSaleAt,
    BigDecimal totalSales,
    BigDecimal totalCommissions,
    BigDecimal pendingCommissions,
    BigDecimal availableCommissions,
    BigDecimal paidCommissions,
    Integer totalOrders,
    Integer totalCouponsUsed,
    BigDecimal conversionRate
) {
    public AffiliateMetricsDTO {
        totalSales = totalSales != null ? totalSales : BigDecimal.ZERO;
        totalCommissions = totalCommissions != null ? totalCommissions : BigDecimal.ZERO;
        pendingCommissions = pendingCommissions != null ? pendingCommissions : BigDecimal.ZERO;
        availableCommissions = availableCommissions != null ? availableCommissions : BigDecimal.ZERO;
        paidCommissions = paidCommissions != null ? paidCommissions : BigDecimal.ZERO;
    }
}
