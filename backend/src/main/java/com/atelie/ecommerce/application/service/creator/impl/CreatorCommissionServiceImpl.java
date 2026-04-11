package com.atelie.ecommerce.application.service.creator.impl;

import com.atelie.ecommerce.application.service.creator.CreatorCommissionService;
import com.atelie.ecommerce.domain.creator.model.CommissionStatus;
import com.atelie.ecommerce.domain.creator.model.CreatorCommission;
import com.atelie.ecommerce.domain.creator.repository.CreatorCommissionRepository;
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
public class CreatorCommissionServiceImpl implements CreatorCommissionService {

    private final CreatorCommissionRepository commissionRepository;

    @Override
    @Transactional(readOnly = true)
    public CreatorCommission findById(UUID id) {
        return commissionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Comissão não encontrada."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CreatorCommission> findByCreatorId(UUID creatorId) {
        return commissionRepository.findByCreatorId(creatorId);
    }

    @Override
    public CreatorCommission calculateCommission(UUID creatorId, UUID orderId, BigDecimal orderSubtotal, BigDecimal commissionRate) {
        BigDecimal commissionValue = CreatorCommission.calculateCommission(orderSubtotal, commissionRate);
        
        return CreatorCommission.builder()
                .id(UUID.randomUUID())
                .creatorId(creatorId)
                .orderId(orderId)
                .value(commissionValue)
                .status(CommissionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .availableAt(CreatorCommission.calculateAvailableAt(LocalDateTime.now()))
                .build();
    }

    @Override
    @Transactional
    public CreatorCommission recordCommission(UUID creatorId, UUID orderId, BigDecimal value) {
        CreatorCommission commission = CreatorCommission.builder()
                .id(UUID.randomUUID())
                .creatorId(creatorId)
                .orderId(orderId)
                .value(value)
                .status(CommissionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .availableAt(CreatorCommission.calculateAvailableAt(LocalDateTime.now()))
                .build();

        log.info("Registrando comissão pendente de R$ {} para o criador {} referente ao pedido {}", 
                value, creatorId, orderId);
        return commissionRepository.save(commission);
    }

    @Override
    @Transactional
    public void releaseCommissions(UUID creatorId) {
        List<CreatorCommission> pendingCommissions = commissionRepository.findByCreatorIdAndStatus(creatorId, CommissionStatus.PENDING);
        
        LocalDateTime now = LocalDateTime.now();
        pendingCommissions.stream()
                .filter(c -> c.getAvailableAt() != null && now.isAfter(c.getAvailableAt()))
                .forEach(c -> {
                    c.setStatus(CommissionStatus.AVAILABLE);
                    c.setUpdatedAt(now);
                    commissionRepository.save(c);
                    log.info("Comissão {} liberada para o criador {}", c.getId(), creatorId);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getCommissionSummary(UUID creatorId) {
        List<CreatorCommission> commissions = commissionRepository.findByCreatorId(creatorId);
        return commissions.stream()
                .filter(c -> c.getStatus() == CommissionStatus.AVAILABLE || c.getStatus() == CommissionStatus.PAID)
                .map(CreatorCommission::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
