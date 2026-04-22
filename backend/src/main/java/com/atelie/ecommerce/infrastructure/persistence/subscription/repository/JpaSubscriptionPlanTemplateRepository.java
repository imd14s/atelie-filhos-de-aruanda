package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;


import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanTemplateEntity;
@Repository
public interface JpaSubscriptionPlanTemplateRepository extends JpaRepository<SubscriptionPlanTemplateEntity, UUID> {
    
    List<SubscriptionPlanTemplateEntity> findByPlanIdAndActiveTrue(UUID planId);
    
    Optional<SubscriptionPlanTemplateEntity> findFirstByPlanIdAndActiveTrue(UUID planId);
    
    Optional<SubscriptionPlanTemplateEntity> findByPlanIdAndActiveTrueAndId(UUID planId, UUID id);
    
    List<SubscriptionPlanTemplateEntity> findByActiveTrue();
}
