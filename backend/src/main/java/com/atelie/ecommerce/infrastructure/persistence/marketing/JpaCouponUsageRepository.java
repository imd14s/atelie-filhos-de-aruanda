package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponUsageEntity;

@Repository
public interface JpaCouponUsageRepository extends JpaRepository<CouponUsageEntity, UUID> {
    long countByCouponCodeAndUserId(String code, UUID userId);

    long countByCouponIdAndUserId(UUID couponId, UUID userId);

    List<CouponUsageEntity> findByUserId(UUID userId);

    List<CouponUsageEntity> findByCouponIdAndUserId(UUID couponId, UUID userId);

    default CouponUsageEntity findFirstByCouponIdAndUserId(UUID couponId, UUID userId) {
        List<CouponUsageEntity> results = findByCouponIdAndUserId(couponId, userId);
        return results.isEmpty() ? null : results.get(0);
    }
}
