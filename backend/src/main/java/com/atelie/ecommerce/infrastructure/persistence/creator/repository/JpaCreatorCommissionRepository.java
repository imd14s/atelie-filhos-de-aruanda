package com.atelie.ecommerce.infrastructure.persistence.creator.repository;

import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorCommissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface JpaCreatorCommissionRepository extends JpaRepository<CreatorCommissionEntity, UUID> {

    List<CreatorCommissionEntity> findByCreatorId(UUID creatorId);

    List<CreatorCommissionEntity> findByOrderId(UUID orderId);

    List<CreatorCommissionEntity> findByCreatorIdAndStatus(UUID creatorId, String status);

    List<CreatorCommissionEntity> findByAvailableAtBefore(LocalDateTime availableAt);

    long countByCreatorId(UUID creatorId);
}
