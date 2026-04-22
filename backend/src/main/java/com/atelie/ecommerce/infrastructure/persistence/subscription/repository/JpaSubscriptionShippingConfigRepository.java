package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;


import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionShippingConfigEntity;
@Repository
public interface JpaSubscriptionShippingConfigRepository extends JpaRepository<SubscriptionShippingConfigEntity, UUID> {
    Optional<SubscriptionShippingConfigEntity> findBySubscriptionId(UUID subscriptionId);
}