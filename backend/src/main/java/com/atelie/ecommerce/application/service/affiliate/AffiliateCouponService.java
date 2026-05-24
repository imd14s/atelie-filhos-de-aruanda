package com.atelie.ecommerce.application.service.affiliate;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;

/**
 * Service for managing self-contained affiliate coupons.
 * Does NOT depend on the generic coupons table.
 */
public interface AffiliateCouponService {

/** Finds an affiliate coupon by its own UUID. */
AffiliateCoupon findById(UUID id);

/** Finds an affiliate coupon by the affiliate's UUID. Throws NotFoundException if missing. */
AffiliateCoupon findByAffiliateId(UUID affiliateId);

/** Finds an affiliate coupon by the affiliate's UUID. Returns Optional. */
Optional<AffiliateCoupon> findByAffiliateIdOptional(UUID affiliateId);

/** Finds an affiliate coupon by its code (e.g. "AXE777"). Returns Optional. */
Optional<AffiliateCoupon> findByCode(String code);

/**
 * Creates a coupon for an affiliate.
 * Called during affiliate creation — every affiliate must have a coupon.
 *
 * @param affiliateId the affiliate UUID
 * @param code the coupon code (same as the affiliate code, e.g. "AXE777")
 * @param discountPercentage the discount percentage (0-5%)
 * @return the created AffiliateCoupon
 */
AffiliateCoupon createAffiliateCoupon(UUID affiliateId, String code, BigDecimal discountPercentage);

/** Updates the discount percentage of an affiliate's coupon. */
AffiliateCoupon updateDiscountPercentage(UUID affiliateId, BigDecimal newPercentage);

/**
 * Validates an affiliate coupon code for checkout.
 * Checks: exists, active, not self-use (affiliate can't use own coupon), per-user limit.
 *
 * @param code the coupon code
 * @param userId the current user's UUID (for self-use and per-user limit checks)
 * @param cartTotal the cart total amount
 * @return CouponValidationResult with discount or error
 */
CouponValidationResult validate(String code, UUID userId, BigDecimal cartTotal);

/**
 * Increments the usage count and records the usage.
 *
 * @param code the coupon code
 * @param userId the user who used it
 * @param orderId the order it was used on
 */
void incrementUsage(String code, UUID userId, UUID orderId);

/**
 * Decrements the usage count and removes the usage record (e.g. on order cancellation).
 *
 * @param code the coupon code
 * @param userId the user
 */
void decrementUsage(String code, UUID userId);
}
