package com.atelie.ecommerce.domain.creator.repository;

import com.atelie.ecommerce.domain.creator.model.CreatorCoupon;

import java.util.Optional;
import java.util.UUID;

public interface CreatorCouponRepository {
    Optional<CreatorCoupon> findById(UUID id);
    Optional<CreatorCoupon> findByCreatorId(UUID creatorId);
    Optional<CreatorCoupon> findByCouponId(UUID couponId);
    CreatorCoupon save(CreatorCoupon coupon);
    boolean existsByCreatorId(UUID creatorId);
    void deleteByCreatorId(UUID creatorId);
}
