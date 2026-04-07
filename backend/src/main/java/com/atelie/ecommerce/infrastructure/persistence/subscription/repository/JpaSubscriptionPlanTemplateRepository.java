package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaSubscriptionPlanTemplateRepository extends JpaRepository<SubscriptionPlanTemplateEntity, UUID> {
    
    List<SubscriptionPlanTemplateEntity> findByPlanIdAndActiveTrue(UUID planId);
    
    Optional<SubscriptionPlanTemplateEntity> findFirstByPlanIdAndActiveTrue(UUID planId);
    
    Optional<SubscriptionPlanTemplateEntity> findByPlanIdAndActiveTrueAndId(UUID planId, UUID id);
    
    List<SubscriptionPlanTemplateEntity> findByActiveTrue();
}
