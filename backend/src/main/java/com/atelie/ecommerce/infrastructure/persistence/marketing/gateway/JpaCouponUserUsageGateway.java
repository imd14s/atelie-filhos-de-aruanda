package com.atelie.ecommerce.infrastructure.persistence.marketing.gateway;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.marketing.gateway.CouponUserUsageGateway;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaCouponUsageRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.CouponUsageEntity;

/**
 * Persistence adapter for coupon usage tracking. Guest redemptions are stored
 * with the checkout e-mail (userId null); account redemptions store the userId
 * and, when available, the e-mail as well — so the same person is counted
 * consistently whether they buy logged in or as a guest.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JpaCouponUserUsageGateway implements CouponUserUsageGateway {

	private final JpaCouponUsageRepository couponUsageRepository;

	@Override
	public int getUsageCount(UUID couponId, UUID userId) {
		return getUsageCount(couponId, userId, null);
	}

	/**
	 * Counts usages with the checkout e-mail first; only when the e-mail has no
	 * record (or was not informed) falls back to the account id. This keeps the
	 * e-mail as the preferred identity for both guests and account holders
	 * without sending nullable parameters to PostgreSQL.
	 *
	 * @param couponId coupon being counted
	 * @param userId   account identifier (nullable — guest usage)
	 * @param email    checkout e-mail (nullable)
	 * @return number of redemptions for the preferred identity
	 */
	@Override
	public int getUsageCount(UUID couponId, UUID userId, String email) {
		String normalizedEmail = normalizeEmail(email);
		if (normalizedEmail != null) {
			long emailUsages = couponUsageRepository.countByCouponIdAndEmail(couponId, normalizedEmail);
			if (emailUsages > 0) {
				return (int) emailUsages;
			}
		}
		return userId != null ? (int) couponUsageRepository.countByCouponIdAndUserId(couponId, userId) : 0;
	}

	@Override
	public void incrementUsage(UUID couponId, UUID userId) {
		incrementUsage(couponId, userId, null, null);
	}

	@Override
	public void incrementUsage(UUID couponId, UUID userId, UUID orderId) {
		incrementUsage(couponId, userId, orderId, null);
	}

	@Override
	public void incrementUsage(UUID couponId, UUID userId, UUID orderId, String email) {
		CouponUsageEntity usage = CouponUsageEntity.builder()
				.userId(userId)
				.orderId(orderId)
				.customerEmail(normalizeEmail(email))
				.build();

		if (couponId != null) {
			CouponEntity coupon = CouponEntity.builder().id(couponId).build();
			usage.setCoupon(coupon);
		}

		couponUsageRepository.save(usage);
	}

	/**
	 * Releases one usage row, preferring the checkout e-mail and falling back to
	 * the account id only when the e-mail has no record. Applies to refunds and
	 * cancellations for both guests and account holders.
	 *
	 * @param couponId coupon whose usage is being released
	 * @param userId   account identifier (nullable — guest usage)
	 * @param email    checkout e-mail (nullable)
	 */
	@Override
	public void decrementUsage(UUID couponId, UUID userId, String email) {
		String normalizedEmail = normalizeEmail(email);
		List<CouponUsageEntity> candidates = normalizedEmail != null
				? couponUsageRepository.findByCouponIdAndEmail(couponId, normalizedEmail)
				: List.of();
		if (candidates.isEmpty() && userId != null) {
			candidates = couponUsageRepository.findByCouponIdAndUserId(couponId, userId);
		}
		if (!candidates.isEmpty()) {
			couponUsageRepository.delete(candidates.get(0));
		}
	}

	@Override
	@Transactional
	public int linkGuestUsagesByEmail(String email, UUID userId) {
		String normalizedEmail = normalizeEmail(email);
		if (normalizedEmail == null || userId == null) {
			return 0;
		}
		int linked = couponUsageRepository.linkGuestUsagesByEmail(normalizedEmail, userId);
		if (linked > 0) {
			log.info("Linked {} guest coupon usages of {} to account {}", linked, normalizedEmail, userId);
		}
		return linked;
	}

	/**
	 * Normalizes an e-mail for identity comparison: trims whitespace and
	 * lowercases (case-insensitive identity), returning null for blank input.
	 * @param email raw e-mail as informed at checkout
	 * @return normalized e-mail, or null when blank
	 */
	private String normalizeEmail(String email) {
		if (email == null) {
			return null;
		}
		String trimmed = email.trim().toLowerCase();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
