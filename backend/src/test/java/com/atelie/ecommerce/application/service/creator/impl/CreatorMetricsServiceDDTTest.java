package com.atelie.ecommerce.application.service.creator.impl;

import com.atelie.ecommerce.application.dto.creator.CreatorMetricsDTO;
import com.atelie.ecommerce.domain.creator.model.CommissionStatus;
import com.atelie.ecommerce.domain.creator.model.CreatorCommission;
import com.atelie.ecommerce.domain.creator.repository.CreatorCommissionRepository;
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
 * DDT Tests for CreatorMetricsService.
 */
class CreatorMetricsServiceDDTTest {

    @Mock
    private CreatorCommissionRepository commissionRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private CreatorMetricsServiceImpl metricsService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("[CF] T01: Consolidação de métricas do dashboard")
    void getDashboardMetrics() {
        // Arrange
        UUID creatorId = UUID.randomUUID();
        
        CreatorCommission c1 = CreatorCommission.builder().value(new BigDecimal("10.00")).status(CommissionStatus.PENDING).build();
        CreatorCommission c2 = CreatorCommission.builder().value(new BigDecimal("20.00")).status(CommissionStatus.AVAILABLE).build();
        CreatorCommission c3 = CreatorCommission.builder().value(new BigDecimal("30.00")).status(CommissionStatus.PAID).build();
        
        when(commissionRepository.findByCreatorId(creatorId)).thenReturn(List.of(c1, c2, c3));
        
        // Mock de vendas (Subtotal de pedidos que usaram o cupom do criador)
        // Precisamos decidir como buscar isso. Por enquanto, assumiremos que o repositório de ordens tem um método para isso.
        when(orderRepository.sumTotalSalesByCreator(creatorId)).thenReturn(new BigDecimal("1000.00"));
        when(orderRepository.countOrdersByCreator(creatorId)).thenReturn(10);

        // Act
        CreatorMetricsDTO metrics = metricsService.getDashboardMetrics(creatorId);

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
