package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanTemplateEntity;

@Repository
public interface JpaSubscriptionPlanTemplateRepository extends JpaRepository<SubscriptionPlanTemplateEntity, UUID> {

	@org.springframework.data.jpa.repository.Query("SELECT t FROM SubscriptionPlanTemplateEntity t WHERE t.plan.id = :planId AND t.active = true")
	List<SubscriptionPlanTemplateEntity> findByPlanIdAndActiveTrue(@org.springframework.data.repository.query.Param("planId") UUID planId);

	@org.springframework.data.jpa.repository.Query("SELECT t FROM SubscriptionPlanTemplateEntity t WHERE t.plan.id = :planId AND t.active = true ORDER BY t.createdAt DESC LIMIT 1")
	Optional<SubscriptionPlanTemplateEntity> findFirstByPlanIdAndActiveTrue(@org.springframework.data.repository.query.Param("planId") UUID planId);

	@org.springframework.data.jpa.repository.Query("SELECT t FROM SubscriptionPlanTemplateEntity t WHERE t.plan.id = :planId AND t.active = true AND t.id = :id")
	Optional<SubscriptionPlanTemplateEntity> findByPlanIdAndActiveTrueAndIdentifier(@org.springframework.data.repository.query.Param("planId") UUID planId, @org.springframework.data.repository.query.Param("id") UUID identifier);

	List<SubscriptionPlanTemplateEntity> findByActiveTrue();
}
