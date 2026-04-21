package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;

@Repository
public interface JpaMarketingSubscriptionRepository extends JpaRepository<SubscriptionEntity, UUID> {
    List<SubscriptionEntity> findByStatusAndNextBillingAtLessThanEqual(String status,
            LocalDateTime now);

    List<SubscriptionEntity> findByUserId(UUID userId);
}
