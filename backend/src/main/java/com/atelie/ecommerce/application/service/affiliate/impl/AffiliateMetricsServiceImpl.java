package com.atelie.ecommerce.application.service.affiliate.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.application.dto.affiliate.AffiliateMetricsDTO;
import com.atelie.ecommerce.application.service.affiliate.AffiliateMetricsService;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.model.CommissionStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCommissionRepository;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AffiliateMetricsServiceImpl implements AffiliateMetricsService {

    private final AffiliateCommissionRepository commissionRepository;
    private final AffiliateRepository affiliateRepository;
    private final OrderRepository orderRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "affiliateMetrics", key = "#affiliateId", unless = "#result == null")
    public AffiliateMetricsDTO getDashboardMetrics(UUID affiliateId) {
        log.info("Calculando métricas para o criador {}", affiliateId);

        Affiliate affiliate = affiliateRepository.findById(affiliateId)
            .orElseThrow(() -> new NotFoundException("Affiliate não encontrado: " + affiliateId));

        List<AffiliateCommission> commissions = commissionRepository.findByAffiliateId(affiliateId);

        BigDecimal totalSales = orderRepository.sumTotalSalesByAffiliate(affiliateId);
        if (totalSales == null) totalSales = BigDecimal.ZERO;

        Integer totalOrders = orderRepository.countOrdersByAffiliate(affiliateId);
        if (totalOrders == null) totalOrders = 0;

        BigDecimal pending = BigDecimal.ZERO;
        BigDecimal available = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal totalCommissions = BigDecimal.ZERO;

        for (AffiliateCommission commission : commissions) {
            BigDecimal commissionValue = commission.getValue() != null ? commission.getValue() : BigDecimal.ZERO;
            totalCommissions = totalCommissions.add(commissionValue);

            if (commission.getStatus() == CommissionStatus.PENDING) {
                pending = pending.add(commissionValue);
            } else if (commission.getStatus() == CommissionStatus.AVAILABLE) {
                available = available.add(commissionValue);
            } else if (commission.getStatus() == CommissionStatus.PAID) {
                paid = paid.add(commissionValue);
            }
        }

        BigDecimal conversionRate = totalOrders > 0 ?
            new BigDecimal("100.00") : BigDecimal.ZERO;

        return new AffiliateMetricsDTO(
            affiliateId.toString(),
            affiliate.getName(),
            affiliate.getEmail(),
            affiliate.getStatus().name(),
            null,
            totalSales,
            totalCommissions,
            pending,
            available,
            paid,
            totalOrders,
            totalOrders,
            conversionRate
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<AffiliateMetricsDTO> getAllDashboardMetrics() {
        log.info("Calculando métricas consolidadas para todos os afiliados");

        List<Affiliate> affiliates = affiliateRepository.findAll();
        List<AffiliateMetricsDTO> metricsList = new ArrayList<>();

        for (Affiliate affiliate : affiliates) {
            AffiliateMetricsDTO metrics = getDashboardMetrics(affiliate.getId());
            metricsList.add(metrics);
        }

        return metricsList;
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalSales(UUID affiliateId) {
        BigDecimal result = orderRepository.sumTotalSalesByAffiliate(affiliateId);
        return result != null ? result : BigDecimal.ZERO;
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getPendingCommissions(UUID affiliateId) {
        return commissionRepository.findByAffiliateIdAndStatus(affiliateId, CommissionStatus.PENDING)
                .stream()
                .map(c -> c.getValue() != null ? c.getValue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getAvailableCommissions(UUID affiliateId) {
        return commissionRepository.findByAffiliateIdAndStatus(affiliateId, CommissionStatus.AVAILABLE)
                .stream()
                .map(c -> c.getValue() != null ? c.getValue() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
