package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.UUID;

public interface CouponUserUsageGateway {
	int getUsageCount(UUID couponId, UUID userId);

	/**
	 * Records one coupon usage event for the given user. Kept for backwards compatibility
	 * with callers that don't carry an order reference (e.g., legacy validation paths).
	 * Production approval flow must use the overload that takes orderId — the underlying
	 * coupon_usages table requires order_id NOT NULL.
	 */
	void incrementUsage(UUID couponId, UUID userId);

	/**
	 * Records one coupon usage event tied to a specific order. This is the canonical
	 * call used during order approval, ensuring the order_id column (NOT NULL) is populated.
	 */
	void incrementUsage(UUID couponId, UUID userId, UUID orderId);

	void decrementUsage(UUID couponId, UUID userId);
}
