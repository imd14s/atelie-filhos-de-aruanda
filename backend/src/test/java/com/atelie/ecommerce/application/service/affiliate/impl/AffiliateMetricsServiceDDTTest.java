package com.atelie.ecommerce.application.service.affiliate.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateMetricsDTO;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.model.CommissionStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCommissionRepository;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

/** DDT Tests for AffiliateMetricsService. */
class AffiliateMetricsServiceDDTTest {

@Mock
    private AffiliateCommissionRepository commissionRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private AffiliateRepository affiliateRepository;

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

        Affiliate affiliate = new Affiliate();
        affiliate.setId(affiliateId);
        affiliate.setName("Test Affiliate");
        affiliate.setEmail("affiliate@test.com");
        affiliate.setStatus(AffiliateStatus.APPROVED);

        when(affiliateRepository.findById(affiliateId)).thenReturn(java.util.Optional.of(affiliate));

        AffiliateCommission c1 = AffiliateCommission.builder().value(new BigDecimal("10.00"))
            .status(CommissionStatus.PENDING).build();
        AffiliateCommission c2 = AffiliateCommission.builder().value(new BigDecimal("20.00"))
            .status(CommissionStatus.AVAILABLE).build();
        AffiliateCommission c3 = AffiliateCommission.builder().value(new BigDecimal("30.00"))
            .status(CommissionStatus.PAID).build();

        when(commissionRepository.findByAffiliateId(affiliateId)).thenReturn(List.of(c1, c2, c3));

        // Mock de vendas (Subtotal de pedidos que usaram o cupom do criador)
        // Precisamos decidir como buscar isso. Por enquanto, assumiremos que o
        // repositório de ordens
        // tem um método para isso.
	when(orderRepository.sumProductSubtotalByAffiliate(affiliateId)).thenReturn(new BigDecimal("1000.00"));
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

    @Test
    @DisplayName("[CF] T02: Consolidação de métricas de todos os afiliados")
    void getAllDashboardMetrics() {
		UUID affiliateId1 = UUID.randomUUID();
		UUID affiliateId2 = UUID.randomUUID();
		UUID orderId1 = UUID.randomUUID();
		UUID orderId2 = UUID.randomUUID();
		UUID orderId3 = UUID.randomUUID();

		Affiliate affiliate1 = new Affiliate();
		affiliate1.setId(affiliateId1);
		affiliate1.setUserId(UUID.randomUUID());
		affiliate1.setName("John Doe");
		affiliate1.setEmail("john@example.com");
		affiliate1.setStatus(AffiliateStatus.APPROVED);
		affiliate1.setCode("CODE1");
		affiliate1.setCommissionRate(new BigDecimal("10"));

		Affiliate affiliate2 = new Affiliate();
		affiliate2.setId(affiliateId2);
		affiliate2.setUserId(UUID.randomUUID());
		affiliate2.setName("Jane Smith");
		affiliate2.setEmail("jane@example.com");
		affiliate2.setStatus(AffiliateStatus.APPROVED);
		affiliate2.setCode("CODE2");
		affiliate2.setCommissionRate(new BigDecimal("15"));

when(affiliateRepository.findAll()).thenReturn(List.of(affiliate1, affiliate2));
        when(affiliateRepository.findById(affiliateId1)).thenReturn(java.util.Optional.of(affiliate1));
        when(affiliateRepository.findById(affiliateId2)).thenReturn(java.util.Optional.of(affiliate2));

        AffiliateCommission c1 = new AffiliateCommission();
		c1.setId(UUID.randomUUID());
		c1.setAffiliateId(affiliateId1);
		c1.setOrderId(orderId1);
		c1.setValue(new BigDecimal("10.00"));
		c1.setStatus(CommissionStatus.PENDING);

		AffiliateCommission c2 = new AffiliateCommission();
		c2.setId(UUID.randomUUID());
		c2.setAffiliateId(affiliateId1);
		c2.setOrderId(orderId2);
		c2.setValue(new BigDecimal("20.00"));
		c2.setStatus(CommissionStatus.AVAILABLE);

		AffiliateCommission c3 = new AffiliateCommission();
		c3.setId(UUID.randomUUID());
		c3.setAffiliateId(affiliateId2);
		c3.setOrderId(orderId3);
		c3.setValue(new BigDecimal("30.00"));
		c3.setStatus(CommissionStatus.PENDING);

		when(commissionRepository.findByAffiliateId(affiliateId1)).thenReturn(List.of(c1, c2));
		when(commissionRepository.findByAffiliateId(affiliateId2)).thenReturn(List.of(c3));

	when(orderRepository.sumProductSubtotalByAffiliate(affiliateId1)).thenReturn(new BigDecimal("1000.00"));
	when(orderRepository.sumProductSubtotalByAffiliate(affiliateId2)).thenReturn(new BigDecimal("2000.00"));
		when(orderRepository.countOrdersByAffiliate(affiliateId1)).thenReturn(10);
		when(orderRepository.countOrdersByAffiliate(affiliateId2)).thenReturn(20);

		List<AffiliateMetricsDTO> metricsList = metricsService.getAllDashboardMetrics();

		assertNotNull(metricsList);
		assertEquals(2, metricsList.size());

		AffiliateMetricsDTO m1 = metricsList.stream().filter(m -> m.totalSales().equals(new BigDecimal("1000.00")))
				.findFirst().orElseThrow();
		AffiliateMetricsDTO m2 = metricsList.stream().filter(m -> m.totalSales().equals(new BigDecimal("2000.00")))
				.findFirst().orElseThrow();

		assertEquals(new BigDecimal("30.00"), m1.totalCommissions());
		assertEquals(new BigDecimal("10.00"), m1.pendingCommissions());
		assertEquals(new BigDecimal("20.00"), m1.availableCommissions());

		assertEquals(new BigDecimal("30.00"), m2.totalCommissions());
		assertEquals(new BigDecimal("30.00"), m2.pendingCommissions());
		assertEquals(BigDecimal.ZERO, m2.availableCommissions());
	}

	@Test
	@DisplayName("[CF] T03: Retornar lista vazia quando não há afiliados")
	void getAllDashboardMetrics_WhenNoAffiliates_ShouldReturnEmptyList() {
		when(affiliateRepository.findAll()).thenReturn(List.of());

		List<AffiliateMetricsDTO> metricsList = metricsService.getAllDashboardMetrics();

		assertNotNull(metricsList);
		assertTrue(metricsList.isEmpty());
	}
}
