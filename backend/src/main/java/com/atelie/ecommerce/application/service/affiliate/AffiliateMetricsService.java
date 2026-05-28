package com.atelie.ecommerce.application.service.affiliate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateMetricsDTO;

/**
 * Interface para o serviço de métricas de Affiliate. Define os contratos para
 * operações de métricas.
 */
public interface AffiliateMetricsService {
	AffiliateMetricsDTO getDashboardMetrics(UUID affiliateId);

	List<AffiliateMetricsDTO> getAllDashboardMetrics();

	BigDecimal getTotalSales(UUID affiliateId);

	BigDecimal getPendingCommissions(UUID affiliateId);

	BigDecimal getAvailableCommissions(UUID affiliateId);
}
