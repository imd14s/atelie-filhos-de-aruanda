package com.atelie.ecommerce.application.service.creator;

import com.atelie.ecommerce.application.dto.creator.CreatorMetricsDTO;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Interface para o serviço de métricas de Creator.
 * Define os contratos para operações de métricas.
 */
public interface CreatorMetricsService {
    CreatorMetricsDTO getDashboardMetrics(UUID creatorId);
    BigDecimal getTotalSales(UUID creatorId);
    BigDecimal getPendingCommissions(UUID creatorId);
    BigDecimal getAvailableCommissions(UUID creatorId);
}
