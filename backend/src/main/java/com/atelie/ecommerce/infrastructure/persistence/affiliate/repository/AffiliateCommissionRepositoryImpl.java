package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCommission;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCommissionRepository;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCommissionEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.mapper.AffiliatePersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AffiliateCommissionRepositoryImpl implements AffiliateCommissionRepository {

    private final JpaAffiliateCommissionRepository jpaRepository;
    private final AffiliatePersistenceMapper mapper;

    @Override
    public Optional<AffiliateCommission> findById(UUID commissionId) {
        return jpaRepository.findById(commissionId).map(mapper::toDomain);
    }

    @Override
    public List<AffiliateCommission> findByAffiliateId(UUID affiliateId) {
        return jpaRepository.findByAffiliateId(affiliateId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AffiliateCommission> findByOrderId(UUID orderId) {
        return jpaRepository.findByOrderId(orderId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AffiliateCommission> findByAffiliateIdAndStatus(UUID affiliateId, com.atelie.ecommerce.domain.affiliate.model.CommissionStatus status) {
        return jpaRepository.findByAffiliateIdAndStatus(affiliateId, status != null ? status.name() : null).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AffiliateCommission> findByAvailableAtBefore(LocalDateTime availableAt) {
        return jpaRepository.findByAvailableAtBefore(availableAt).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public AffiliateCommission save(AffiliateCommission commission) {
        AffiliateCommissionEntity entity = mapper.toEntity(commission);
        return mapper.toDomain(jpaRepository.save(entity));
    }

    @Override
    public long countByAffiliateId(UUID affiliateId) {
        return jpaRepository.countByAffiliateId(affiliateId);
    }
}
