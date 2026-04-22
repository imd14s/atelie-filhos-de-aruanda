package com.atelie.ecommerce.infrastructure.persistence.subscription.repository;


import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCouponEntity;
@Repository
public interface JpaSubscriptionCouponRepository extends JpaRepository<SubscriptionCouponEntity, UUID> {

    List<SubscriptionCouponEntity> findBySubscriptionId(UUID subscriptionId);

    List<SubscriptionCouponEntity> findBySubscriptionIdAndActiveTrue(UUID subscriptionId);

    Optional<SubscriptionCouponEntity> findByCode(String code);

    Optional<SubscriptionCouponEntity> findByCodeAndSubscriptionId(String code, UUID subscriptionId);
}