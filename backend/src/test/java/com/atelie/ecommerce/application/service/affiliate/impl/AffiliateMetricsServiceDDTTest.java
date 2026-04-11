package com.atelie.ecommerce.application.service.affiliate.impl;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateMetricsDTO;
import com.atelie.ecommerce.domain.affiliate.model.CommissionStatus;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCommissionRepository;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * DDT Tests for AffiliateMetricsService.
 */
class AffiliateMetricsServiceDDTTest {

    @Mock
    private AffiliateCommissionRepository commissionRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private AffiliateMetricsServiceImpl metricsService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("[CF] T01: Consolidação de métricas do dashboard")
    void getDashboardMetrics() {
        // Arrange
        UUID affiliateId = UUID.randomUUID();
        
        AffiliateCommission c1 = AffiliateCommission.builder().value(new BigDecimal("10.00")).status(CommissionStatus.PENDING).build();
        AffiliateCommission c2 = AffiliateCommission.builder().value(new BigDecimal("20.00")).status(CommissionStatus.AVAILABLE).build();
        AffiliateCommission c3 = AffiliateCommission.builder().value(new BigDecimal("30.00")).status(CommissionStatus.PAID).build();
        
        when(commissionRepository.findByAffiliateId(affiliateId)).thenReturn(List.of(c1, c2, c3));
        
        // Mock de vendas (Subtotal de pedidos que usaram o cupom do criador)
        // Precisamos decidir como buscar isso. Por enquanto, assumiremos que o repositório de ordens tem um método para isso.
        when(orderRepository.sumTotalSalesByAffiliate(affiliateId)).thenReturn(new BigDecimal("1000.00"));
        when(orderRepository.countOrdersByAffiliate(affiliateId)).thenReturn(10);

        // Act
        AffiliateMetricsDTO metrics = metricsService.getDashboardMetrics(affiliateId);

        // Assert
        assertNotNull(metrics);
        assertEquals(new BigDecimal("1000.00"), metrics.totalSales());
        assertEquals(new BigDecimal("60.00"), metrics.totalCommissions());
        assertEquals(new BigDecimal("10.00"), metrics.pendingCommissions());
        assertEquals(new BigDecimal("20.00"), metrics.availableCommissions());
        assertEquals(new BigDecimal("30.00"), metrics.paidCommissions());
        assertEquals(10, metrics.totalOrders());
    }
}
