package com.atelie.ecommerce.infrastructure.persistence.marketing.gateway;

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

	@Override
	public int getUsageCount(UUID couponId, UUID userId, String email) {
		return (int) couponUsageRepository.countByCouponIdAndUserIdOrEmail(couponId, userId, normalizeEmail(email));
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

	@Override
	public void decrementUsage(UUID couponId, UUID userId) {
		decrementUsage(couponId, userId, null);
	}

	@Override
	public void decrementUsage(UUID couponId, UUID userId, String email) {
		var candidates = couponUsageRepository.findByCouponIdAndUserIdOrEmail(couponId, userId, normalizeEmail(email));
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
