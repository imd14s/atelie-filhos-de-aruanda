package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCouponEntity;

/**
 * Spring Data JPA repository for {@link AffiliateCouponEntity}.
 * Queries the self-contained {@code affiliate_coupons} table.
 */
@Repository
public interface JpaAffiliateCouponRepository extends JpaRepository<AffiliateCouponEntity, UUID> {

/** Finds an affiliate coupon by the affiliate's UUID. */
Optional<AffiliateCouponEntity> findByAffiliateId(UUID affiliateId);

/** Finds an affiliate coupon by its code (e.g. "AXE777"). */
Optional<AffiliateCouponEntity> findByCode(String code);

/** Checks if an affiliate already has a coupon. */
boolean existsByAffiliateId(UUID affiliateId);

/** Deletes the coupon for a given affiliate. */
void deleteByAffiliateId(UUID affiliateId);
}
