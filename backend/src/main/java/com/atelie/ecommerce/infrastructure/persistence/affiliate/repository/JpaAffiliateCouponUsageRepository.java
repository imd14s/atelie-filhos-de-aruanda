package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateCouponUsageEntity;

/**
 * Spring Data JPA repository for {@link AffiliateCouponUsageEntity}.
 * Queries the {@code affiliate_coupon_usages} table.
 */
@Repository
public interface JpaAffiliateCouponUsageRepository extends JpaRepository<AffiliateCouponUsageEntity, UUID> {

/** Counts how many times a user used a given affiliate coupon. */
long countByAffiliateCouponIdAndUserId(UUID affiliateCouponId, UUID userId);

/** Finds the first usage record for a given affiliate coupon and user. */
AffiliateCouponUsageEntity findFirstByAffiliateCouponIdAndUserId(UUID affiliateCouponId, UUID userId);

/** Deletes a specific usage record. */
void delete(AffiliateCouponUsageEntity entity);
}
