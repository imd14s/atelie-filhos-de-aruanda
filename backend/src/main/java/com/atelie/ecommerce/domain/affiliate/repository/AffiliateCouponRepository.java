package com.atelie.ecommerce.domain.affiliate.repository;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;

import java.util.Optional;
import java.util.UUID;

public interface AffiliateCouponRepository {
    Optional<AffiliateCoupon> findById(UUID couponId);
    Optional<AffiliateCoupon> findByAffiliateId(UUID affiliateId);
    Optional<AffiliateCoupon> findByCouponId(UUID couponId);
    AffiliateCoupon save(AffiliateCoupon coupon);
    boolean existsByAffiliateId(UUID affiliateId);
    void deleteByAffiliateId(UUID affiliateId);
}
