package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionShippingConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaSubscriptionShippingConfigRepository extends JpaRepository<SubscriptionShippingConfigEntity, UUID> {
    Optional<SubscriptionShippingConfigEntity> findBySubscriptionId(UUID subscriptionId);
}