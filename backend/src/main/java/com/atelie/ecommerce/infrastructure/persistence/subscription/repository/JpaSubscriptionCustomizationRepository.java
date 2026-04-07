package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCustomizationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaSubscriptionCustomizationRepository extends JpaRepository<SubscriptionCustomizationEntity, UUID> {
    
    List<SubscriptionCustomizationEntity> findByUserId(UUID userId);
    
    List<SubscriptionCustomizationEntity> findByUserIdAndStatus(UUID userId, SubscriptionCustomizationEntity.SubscriptionCustomizationStatus status);
    
    Optional<SubscriptionCustomizationEntity> findByUserIdAndPlanIdAndStatus(UUID userId, UUID planId, SubscriptionCustomizationEntity.SubscriptionCustomizationStatus status);
    
    Optional<SubscriptionCustomizationEntity> findByIdAndUserId(UUID id, UUID userId);
}
