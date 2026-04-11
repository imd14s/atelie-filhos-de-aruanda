package com.atelie.ecommerce.application.service.creator.impl;

import com.atelie.ecommerce.application.dto.creator.CreatorMetricsDTO;
import com.atelie.ecommerce.application.service.creator.CreatorMetricsService;
import com.atelie.ecommerce.domain.creator.model.CommissionStatus;
import com.atelie.ecommerce.domain.creator.model.CreatorCommission;
import com.atelie.ecommerce.domain.creator.repository.CreatorCommissionRepository;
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
public class CreatorMetricsServiceImpl implements CreatorMetricsService {

    private final CreatorCommissionRepository commissionRepository;
    private final OrderRepository orderRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "creatorMetrics", key = "#creatorId", unless = "#result == null")
    public CreatorMetricsDTO getDashboardMetrics(UUID creatorId) {
        log.info("Calculando métricas para o criador {}", creatorId);

        List<CreatorCommission> commissions = commissionRepository.findByCreatorId(creatorId);
        
        BigDecimal totalSales = orderRepository.sumTotalSalesByCreator(creatorId);
        if (totalSales == null) totalSales = BigDecimal.ZERO;

        Integer totalOrders = orderRepository.countOrdersByCreator(creatorId);
        if (totalOrders == null) totalOrders = 0;

        BigDecimal pending = BigDecimal.ZERO;
        BigDecimal available = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal totalCommissions = BigDecimal.ZERO;

        for (CreatorCommission c : commissions) {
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

        return new CreatorMetricsDTO(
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
    public BigDecimal getTotalSales(UUID creatorId) {
        return orderRepository.sumTotalSalesByCreator(creatorId);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getPendingCommissions(UUID creatorId) {
        return commissionRepository.findByCreatorIdAndStatus(creatorId, CommissionStatus.PENDING)
                .stream()
                .map(CreatorCommission::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getAvailableCommissions(UUID creatorId) {
        return commissionRepository.findByCreatorIdAndStatus(creatorId, CommissionStatus.AVAILABLE)
                .stream()
                .map(CreatorCommission::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
