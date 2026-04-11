package com.atelie.ecommerce.application.service.affiliate.impl;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateMetricsDTO;
import com.atelie.ecommerce.application.service.affiliate.AffiliateMetricsService;
import com.atelie.ecommerce.domain.affiliate.model.CommissionStatus;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCommissionRepository;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AffiliateMetricsServiceImpl implements AffiliateMetricsService {

    private final AffiliateCommissionRepository commissionRepository;
    private final OrderRepository orderRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "affiliateMetrics", key = "#affiliateId", unless = "#result == null")
    public AffiliateMetricsDTO getDashboardMetrics(UUID affiliateId) {
        log.info("Calculando métricas para o criador {}", affiliateId);

        List<AffiliateCommission> commissions = commissionRepository.findByAffiliateId(affiliateId);
        
        BigDecimal totalSales = orderRepository.sumTotalSalesByAffiliate(affiliateId);
        if (totalSales == null) totalSales = BigDecimal.ZERO;

        Integer totalOrders = orderRepository.countOrdersByAffiliate(affiliateId);
        if (totalOrders == null) totalOrders = 0;

        BigDecimal pending = BigDecimal.ZERO;
        BigDecimal available = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal totalCommissions = BigDecimal.ZERO;

        for (AffiliateCommission c : commissions) {
            BigDecimal val = c.getValue() != null ? c.getValue() : BigDecimal.ZERO;
            totalCommissions = totalCommissions.add(val);
            
            if (c.getStatus() == CommissionStatus.PENDING) {
                pending = pending.add(val);
            } else if (c.getStatus() == CommissionStatus.AVAILABLE) {
                available = available.add(val);
            } else if (c.getStatus() == CommissionStatus.PAID) {
                paid = paid.add(val);
            }
        }

        // Simulação de taxa de conversão (Orders / Visitas se tivéssemos esse dado)
        // Por enquanto, apenas retornamos métricas baseadas em vendas
        BigDecimal conversionRate = totalOrders > 0 ? 
                new BigDecimal("100.00") : BigDecimal.ZERO; 

        return new AffiliateMetricsDTO(
                totalSales,
                totalCommissions,
                pending,
                available,
                paid,
                totalOrders,
                totalOrders, // totalCouponsUsed (assumindo 1 por ordem)
                conversionRate
        );
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalSales(UUID affiliateId) {
        return orderRepository.sumTotalSalesByAffiliate(affiliateId);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getPendingCommissions(UUID affiliateId) {
        return commissionRepository.findByAffiliateIdAndStatus(affiliateId, CommissionStatus.PENDING)
                .stream()
                .map(AffiliateCommission::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getAvailableCommissions(UUID affiliateId) {
        return commissionRepository.findByAffiliateIdAndStatus(affiliateId, CommissionStatus.AVAILABLE)
                .stream()
                .map(AffiliateCommission::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
