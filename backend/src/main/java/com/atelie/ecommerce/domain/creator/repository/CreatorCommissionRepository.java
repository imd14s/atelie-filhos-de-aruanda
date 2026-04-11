package com.atelie.ecommerce.domain.creator.repository;

import com.atelie.ecommerce.domain.creator.model.CreatorCommission;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CreatorCommissionRepository {
    Optional<CreatorCommission> findById(UUID id);
    List<CreatorCommission> findByCreatorId(UUID creatorId);
    List<CreatorCommission> findByOrderId(UUID orderId);
    List<CreatorCommission> findByCreatorIdAndStatus(UUID creatorId, com.atelie.ecommerce.domain.creator.model.CommissionStatus status);
    List<CreatorCommission> findByAvailableAtBefore(LocalDateTime availableAt);
    CreatorCommission save(CreatorCommission commission);
    long countByCreatorId(UUID creatorId);
}
