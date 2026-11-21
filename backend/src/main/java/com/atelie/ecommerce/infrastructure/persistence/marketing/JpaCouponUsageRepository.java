package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponUsageEntity;

/**
 * Persistence queries for coupon redemption records. Supports both
 * authenticated (userId) and guest (customerEmail) usage tracking, plus the
 * account-creation backfill that links past guest usages to the new account.
 */
@Repository
public interface JpaCouponUsageRepository extends JpaRepository<CouponUsageEntity, UUID> {
	@org.springframework.data.jpa.repository.Query("SELECT COUNT(u) FROM CouponUsageEntity u WHERE u.coupon.code = :code AND u.userId = :userId")
	long countByCouponCodeAndUserId(@org.springframework.data.repository.query.Param("code") String code, @org.springframework.data.repository.query.Param("userId") UUID userId);

	@org.springframework.data.jpa.repository.Query("SELECT COUNT(u) FROM CouponUsageEntity u WHERE u.coupon.id = :couponId AND u.userId = :userId")
	long countByCouponIdAndUserId(@org.springframework.data.repository.query.Param("couponId") UUID couponId, @org.springframework.data.repository.query.Param("userId") UUID userId);

	/**
	 * Counts redemptions registered with the given checkout e-mail. The e-mail
	 * is the preferred identity for the per-user limit: both guests and account
	 * holders inform it at checkout. Kept as a dedicated query (instead of a
	 * combined id-or-e-mail predicate) so no nullable parameter is ever sent to
	 * PostgreSQL — {@code :param IS NOT NULL} with a null UUID/String makes the
	 * database fail with "could not determine data type of parameter".
	 *
	 * @param couponId coupon being counted
	 * @param email    normalized checkout e-mail (never null when called)
	 * @return number of usage rows for this e-mail
	 */
	@org.springframework.data.jpa.repository.Query("SELECT COUNT(u) FROM CouponUsageEntity u WHERE u.coupon.id = :couponId "
			+ "AND LOWER(u.customerEmail) = LOWER(:email)")
	long countByCouponIdAndEmail(@org.springframework.data.repository.query.Param("couponId") UUID couponId,
			@org.springframework.data.repository.query.Param("email") String email);

	List<CouponUsageEntity> findByUserId(UUID userId);

	@org.springframework.data.jpa.repository.Query("SELECT u FROM CouponUsageEntity u WHERE u.coupon.id = :couponId AND u.userId = :userId")
	List<CouponUsageEntity> findByCouponIdAndUserId(@org.springframework.data.repository.query.Param("couponId") UUID couponId, @org.springframework.data.repository.query.Param("userId") UUID userId);

	/**
	 * Usage rows of a coupon registered with the given checkout e-mail. Used by
	 * the refund/cancel flow to release the e-mail-first identity.
	 *
	 * @param couponId coupon whose usage is being released
	 * @param email    normalized checkout e-mail (never null when called)
	 * @return usage rows for this e-mail
	 */
	@org.springframework.data.jpa.repository.Query("SELECT u FROM CouponUsageEntity u WHERE u.coupon.id = :couponId "
			+ "AND LOWER(u.customerEmail) = LOWER(:email)")
	List<CouponUsageEntity> findByCouponIdAndEmail(@org.springframework.data.repository.query.Param("couponId") UUID couponId,
			@org.springframework.data.repository.query.Param("email") String email);

	/**
	 * Links past guest usages (registered by checkout e-mail) to a newly
	 * verified account, so the per-user history is consolidated. Runs once at
	 * account verification.
	 *
	 * @param email  verified account e-mail
	 * @param userId id of the account
	 * @return number of usage rows linked
	 */
	@Modifying
	@org.springframework.data.jpa.repository.Query("UPDATE CouponUsageEntity u SET u.userId = :userId "
			+ "WHERE u.userId IS NULL AND LOWER(u.customerEmail) = LOWER(:email)")
	int linkGuestUsagesByEmail(@org.springframework.data.repository.query.Param("email") String email,
			@org.springframework.data.repository.query.Param("userId") UUID userId);

	default CouponUsageEntity findFirstByCouponIdAndUserId(UUID couponId, UUID userId) {
		List<CouponUsageEntity> results = findByCouponIdAndUserId(couponId, userId);
		return results.isEmpty() ? null : results.get(0);
	}
}
