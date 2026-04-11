package com.atelie.ecommerce.infrastructure.persistence.creator.repository;

import com.atelie.ecommerce.domain.creator.model.CreatorCommission;
import com.atelie.ecommerce.domain.creator.repository.CreatorCommissionRepository;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorCommissionEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.mapper.CreatorPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CreatorCommissionRepositoryImpl implements CreatorCommissionRepository {

    private final JpaCreatorCommissionRepository jpaRepository;
    private final CreatorPersistenceMapper mapper;

    @Override
    public Optional<CreatorCommission> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<CreatorCommission> findByCreatorId(UUID creatorId) {
        return jpaRepository.findByCreatorId(creatorId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<CreatorCommission> findByOrderId(UUID orderId) {
        return jpaRepository.findByOrderId(orderId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<CreatorCommission> findByCreatorIdAndStatus(UUID creatorId, com.atelie.ecommerce.domain.creator.model.CommissionStatus status) {
        return jpaRepository.findByCreatorIdAndStatus(creatorId, status != null ? status.name() : null).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<CreatorCommission> findByAvailableAtBefore(LocalDateTime availableAt) {
        return jpaRepository.findByAvailableAtBefore(availableAt).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public CreatorCommission save(CreatorCommission commission) {
        CreatorCommissionEntity entity = mapper.toEntity(commission);
        return mapper.toDomain(jpaRepository.save(entity));
    }

    @Override
    public long countByCreatorId(UUID creatorId) {
        return jpaRepository.countByCreatorId(creatorId);
    }
}
