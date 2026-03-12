package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponUsageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface JpaCouponUsageRepository extends JpaRepository<CouponUsageEntity, UUID> {
    long countByCouponCodeAndUserId(String code, UUID userId);

    List<CouponUsageEntity> findByUserId(UUID userId);
}
