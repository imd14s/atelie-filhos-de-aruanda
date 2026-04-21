package com.atelie.ecommerce.domain.affiliate.repository;

import java.util.Optional;
import java.util.UUID;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;

public interface AffiliateCouponRepository {
    Optional<AffiliateCoupon> findById(UUID couponId);
    Optional<AffiliateCoupon> findByAffiliateId(UUID affiliateId);
    Optional<AffiliateCoupon> findByCouponId(UUID couponId);
    AffiliateCoupon save(AffiliateCoupon coupon);
    boolean existsByAffiliateId(UUID affiliateId);
    void deleteByAffiliateId(UUID affiliateId);
}
