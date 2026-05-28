package com.atelie.ecommerce.domain.affiliate.repository;

import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;

/**
 * Domain repository for AffiliateCoupon.
 * Self-contained — does NOT reference the generic coupons table.
 */
public interface AffiliateCouponRepository {

/** Finds an affiliate coupon by its own UUID. */
Optional<AffiliateCoupon> findById(UUID id);

/** Finds an affiliate coupon by the affiliate's UUID. */
Optional<AffiliateCoupon> findByAffiliateId(UUID affiliateId);

/** Finds an affiliate coupon by its code (e.g. "AXE777"). */
Optional<AffiliateCoupon> findByCode(String code);

/** Saves an affiliate coupon. */
AffiliateCoupon save(AffiliateCoupon coupon);

/** Checks if an affiliate already has a coupon. */
boolean existsByAffiliateId(UUID affiliateId);

/** Deletes the coupon for a given affiliate. */
void deleteByAffiliateId(UUID affiliateId);
}
