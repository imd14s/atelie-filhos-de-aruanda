package com.atelie.ecommerce.domain.affiliate.gateway;

import java.util.UUID;

/**
 * Gateway for tracking per-user usage of affiliate coupons.
 * Queries the {@code affiliate_coupon_usages} table.
 */
public interface AffiliateCouponUsageGateway {

/** Returns how many times a user has used a given affiliate coupon. */
int getUsageCount(UUID affiliateCouponId, UUID userId);

/** Records a coupon usage by a user for a given order. */
void incrementUsage(UUID affiliateCouponId, UUID userId, UUID orderId);

/** Removes a coupon usage record (e.g. on order cancellation). */
void decrementUsage(UUID affiliateCouponId, UUID userId);
}
