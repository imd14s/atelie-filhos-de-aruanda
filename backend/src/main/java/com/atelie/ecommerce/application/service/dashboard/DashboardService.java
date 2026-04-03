package com.atelie.ecommerce.application.service.dashboard;

import com.atelie.ecommerce.api.dashboard.dto.DashboardSummaryResponse;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Service para orquestração de dados do dashboard administrativo.
 * Encapsula a lógica de agregação de métricas e status do sistema.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final JpaProductRepository productRepository;
    private final OrderRepository orderRepository;

    /**
     * Calcula o resumo estatístico para a home do dashboard.
     * 
     * @return DTO com métricas principais.
     */
    public DashboardSummaryResponse getSummary() {
        long totalProducts = productRepository.count();
        BigDecimal totalSales = orderRepository.sumTotalSales();
        if (totalSales == null) totalSales = BigDecimal.ZERO;
        long pendingOrders = orderRepository.countPendingOrders();
        int lowStockAlerts = productRepository.findCriticalStock().size();

        return DashboardSummaryResponse.builder()
                .totalProducts(totalProducts)
                .totalSales(totalSales)
                .pendingOrders(pendingOrders)
                .lowStockAlerts(lowStockAlerts)
                .build();
    }
}
