package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.UUID;

/**
 * Usage tracking for coupon redemption limits ("usage limit per user").
 * Identity can be an account (userId) or, for guest checkouts, the e-mail
 * typed at checkout. Both are matched — an e-mail that later becomes an
 * account keeps counting as the same person.
 */
public interface CouponUserUsageGateway {

	/**
	 * Counts redemptions of the coupon by the given identity.
	 * @param couponId coupon being counted
	 * @param userId account identifier (nullable — guest usage)
	 * @return number of recorded redemptions for the identity
	 */
	int getUsageCount(UUID couponId, UUID userId);

	/**
	 * Counts redemptions of the coupon by account and/or checkout e-mail.
	 * A redemption matches when its userId equals the informed user OR its
	 * e-mail matches (case-insensitive) the informed e-mail.
	 *
	 * @param couponId coupon being counted
	 * @param userId   account identifier (nullable)
	 * @param email    checkout e-mail (nullable)
	 * @return number of redemptions matched by any of the identities
	 */
	int getUsageCount(UUID couponId, UUID userId, String email);

	/**
	 * Records one coupon usage event for the given user. Kept for backwards
	 * compatibility with callers that don't carry an order reference (e.g.,
	 * legacy validation paths). Production approval flow must use the overload
	 * that takes orderId — the underlying coupon_usages table requires
	 * order_id NOT NULL.
	 */
	void incrementUsage(UUID couponId, UUID userId);

	/**
	 * Records one coupon usage event tied to a specific order. This is the
	 * canonical call used during order approval, ensuring the order_id column
	 * (NOT NULL) is populated.
	 */
	void incrementUsage(UUID couponId, UUID userId, UUID orderId);

	/**
	 * Records one coupon usage event tied to an order, with the full identity:
	 * account id when logged and the checkout e-mail (always, when available).
	 * For guest checkouts the e-mail alone is the identity that enforces the
	 * per-user limit.
	 *
	 * @param couponId coupon being redeemed
	 * @param userId   account identifier (nullable — guest usage)
	 * @param orderId  order that consumed the coupon
	 * @param email    checkout e-mail (nullable)
	 */
	void incrementUsage(UUID couponId, UUID userId, UUID orderId, String email);

	/**
	 * Releases one redemption of the coupon for the identity (userId or
	 * checkout e-mail) after refund/cancel, allowing the coupon to be used
	 * again.
	 *
	 * @param couponId coupon released
	 * @param userId   account identifier (nullable)
	 * @param email    checkout e-mail (nullable)
	 */
	void decrementUsage(UUID couponId, UUID userId, String email);

	/**
	 * Legacy overload without checkout e-mail (callers that only know the
	 * account). Delegates to the e-mail-aware variant with no e-mail.
	 */
	default void decrementUsage(UUID couponId, UUID userId) {
		decrementUsage(couponId, userId, null);
	}

	/**
	 * Links past guest usages registered with the e-mail to a newly verified
	 * account (called once at account verification).
	 *
	 * @param email  verified account e-mail
	 * @param userId id of the account
	 * @return number of usage rows linked
	 */
	int linkGuestUsagesByEmail(String email, UUID userId);
}
