package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCustomizationEntity;

@Repository
public interface JpaSubscriptionCustomizationRepository extends JpaRepository<SubscriptionCustomizationEntity, UUID> {

	@org.springframework.data.jpa.repository.Query("SELECT c FROM SubscriptionCustomizationEntity c WHERE c.user.id = :userId")
	List<SubscriptionCustomizationEntity> findByUserId(@org.springframework.data.repository.query.Param("userId") UUID userId);

	@org.springframework.data.jpa.repository.Query("SELECT c FROM SubscriptionCustomizationEntity c WHERE c.user.id = :userId AND c.status = :status")
	List<SubscriptionCustomizationEntity> findByUserIdAndStatus(@org.springframework.data.repository.query.Param("userId") UUID userId,
			@org.springframework.data.repository.query.Param("status") SubscriptionCustomizationEntity.SubscriptionCustomizationStatus status);

	@org.springframework.data.jpa.repository.Query("SELECT c FROM SubscriptionCustomizationEntity c WHERE c.user.id = :userId AND c.plan.id = :planId AND c.status = :status")
	Optional<SubscriptionCustomizationEntity> findByUserIdAndPlanIdAndStatus(@org.springframework.data.repository.query.Param("userId") UUID userId, @org.springframework.data.repository.query.Param("planId") UUID planId,
			@org.springframework.data.repository.query.Param("status") SubscriptionCustomizationEntity.SubscriptionCustomizationStatus status);

	@org.springframework.data.jpa.repository.Query("SELECT c FROM SubscriptionCustomizationEntity c WHERE c.id = :id AND c.user.id = :userId")
	Optional<SubscriptionCustomizationEntity> findByIdentifierAndUserId(@org.springframework.data.repository.query.Param("id") UUID identifier, @org.springframework.data.repository.query.Param("userId") UUID userId);
}
