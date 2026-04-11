package com.atelie.ecommerce.application.service.affiliate.impl;

import com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService;
import com.atelie.ecommerce.domain.affiliate.model.CommissionStatus;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCommissionRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AffiliateCommissionServiceImpl implements AffiliateCommissionService {

    private final AffiliateCommissionRepository commissionRepository;

    @Override
    @Transactional(readOnly = true)
    public AffiliateCommission findById(UUID id) {
        return commissionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Comissão não encontrada."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AffiliateCommission> findByAffiliateId(UUID affiliateId) {
        return commissionRepository.findByAffiliateId(affiliateId);
    }

    @Override
    public AffiliateCommission calculateCommission(UUID affiliateId, UUID orderId, BigDecimal orderSubtotal, BigDecimal commissionRate) {
        BigDecimal commissionValue = AffiliateCommission.calculateCommission(orderSubtotal, commissionRate);
        
        return AffiliateCommission.builder()
                .id(UUID.randomUUID())
                .affiliateId(affiliateId)
                .orderId(orderId)
                .value(commissionValue)
                .status(CommissionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .availableAt(AffiliateCommission.calculateAvailableAt(LocalDateTime.now()))
                .build();
    }

    @Override
    @Transactional
    public AffiliateCommission recordCommission(UUID affiliateId, UUID orderId, BigDecimal value) {
        AffiliateCommission commission = AffiliateCommission.builder()
                .id(UUID.randomUUID())
                .affiliateId(affiliateId)
                .orderId(orderId)
                .value(value)
                .status(CommissionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .availableAt(AffiliateCommission.calculateAvailableAt(LocalDateTime.now()))
                .build();

        log.info("Registrando comissão pendente de R$ {} para o criador {} referente ao pedido {}", 
                value, affiliateId, orderId);
        return commissionRepository.save(commission);
    }

    @Override
    @Transactional
    public void releaseCommissions(UUID affiliateId) {
        List<AffiliateCommission> pendingCommissions = commissionRepository.findByAffiliateIdAndStatus(affiliateId, CommissionStatus.PENDING);
        
        LocalDateTime now = LocalDateTime.now();
        pendingCommissions.stream()
                .filter(c -> c.getAvailableAt() != null && now.isAfter(c.getAvailableAt()))
                .forEach(c -> {
                    c.setStatus(CommissionStatus.AVAILABLE);
                    c.setUpdatedAt(now);
                    commissionRepository.save(c);
                    log.info("Comissão {} liberada para o criador {}", c.getId(), affiliateId);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getCommissionSummary(UUID affiliateId) {
        List<AffiliateCommission> commissions = commissionRepository.findByAffiliateId(affiliateId);
        return commissions.stream()
                .filter(c -> c.getStatus() == CommissionStatus.AVAILABLE || c.getStatus() == CommissionStatus.PAID)
                .map(AffiliateCommission::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
