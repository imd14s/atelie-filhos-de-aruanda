package com.atelie.ecommerce.application.service.marketing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;
import com.atelie.ecommerce.domain.marketing.gateway.CouponUserUsageGateway;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.CouponDiscountPolicy;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.subscription.service.SubscriptionValidationService;

@Slf4j
@Service
@RequiredArgsConstructor
public class CouponService {

private final CouponGateway couponGateway;
private final ProductVariantRepository variantRepository;
private final CouponUserUsageGateway couponUserUsageGateway;
private final SubscriptionValidationService subscriptionValidationService;
private final AffiliateCouponService affiliateCouponService;

	@Transactional(readOnly = true)
	public org.springframework.data.domain.Page<Coupon> getAll(org.springframework.data.domain.Pageable pageable) {
		return couponGateway.findAll(pageable);
	}

	/**
	 * Returns the promotional coupons safe to advertise to anonymous visitors:
	 * marked public, active, general (no owner), not expired, not subscription-gated
	 * and with the global usage cap not yet exhausted. Backs the global coupon banner
	 * (PublicCouponBanner) so anonymous users never see private/affiliate coupon codes.
	 */
	@Transactional(readOnly = true)
	public Page<Coupon> getPublicCoupons(Pageable pageable) {
		LocalDateTime currentMoment = LocalDateTime.now();
		List<Coupon> publicCoupons = couponGateway.findAll().stream()
				.filter(coupon -> Boolean.TRUE.equals(coupon.getIsPublic()))
				.filter(coupon -> Boolean.TRUE.equals(coupon.getActive()))
				.filter(coupon -> coupon.getOwnerId() == null)
				.filter(coupon -> !Boolean.TRUE.equals(coupon.getRequiresSubscription()))
				.filter(coupon -> coupon.getEndDate() == null || coupon.getEndDate().isAfter(currentMoment))
				.filter(coupon -> coupon.getUsageLimit() == null
						|| (coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) < coupon.getUsageLimit())
				.collect(java.util.stream.Collectors.toList());
		return new PageImpl<>(publicCoupons, pageable, publicCoupons.size());
	}

	/**
	 * Strips leading/trailing whitespace from a coupon code so that pasted
	 * input ("BEMVINDO50 ") and database lookups produce the same key.
	 * @param code the raw code as received from the caller
	 * @return the trimmed code, or null if the input was null/blank
	 */
	private String normalizeCode(String code) {
		if (code == null) {
			return null;
		}
		String trimmed = code.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	@Transactional
	public Coupon create(Coupon coupon) {
		coupon.setCode(normalizeCode(coupon.getCode()));
		if (couponGateway.findByCode(coupon.getCode()).isPresent()) {
			throw new IllegalArgumentException("Código de cupom já existe.");
		}

		validateCouponValue(coupon);

		if (coupon.getUsedCount() == null) {
			coupon.setUsedCount(0);
		}
		if (coupon.getActive() == null) {
			coupon.setActive(true);
		}
		if (coupon.getIsPublic() == null) {
			coupon.setIsPublic(true);
		}
		return couponGateway.save(coupon);
	}

	@Transactional(readOnly = true)
	public Optional<Coupon> findById(UUID couponId) {
		return couponGateway.findById(couponId);
	}

	@Transactional(readOnly = true)
	public Optional<Coupon> findByCode(String code) {
		return couponGateway.findByCode(normalizeCode(code));
	}

	@Transactional
	public Coupon update(UUID couponId, Coupon details) {
		details.setCode(normalizeCode(details.getCode()));
		validateCouponValue(details);
		return couponGateway.findById(couponId).map(existing -> {
			existing.setCode(details.getCode());
			existing.setType(details.getType());
			existing.setValue(details.getValue());
			existing.setUsageLimit(details.getUsageLimit());
			existing.setUsageLimitPerUser(details.getUsageLimitPerUser());
			existing.setMinPurchaseValue(details.getMinPurchaseValue());
			existing.setStartDate(details.getStartDate());
			existing.setEndDate(details.getEndDate());
			existing.setOwnerId(details.getOwnerId());
			existing.setActive(details.getActive());
			existing.setValidProductIds(details.getValidProductIds());
			existing.setIsPublic(details.getIsPublic());
			existing.setRequiresSubscription(details.getRequiresSubscription());
			return couponGateway.save(existing);
		}).orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Cupom não encontrado."));
	}

	@Transactional
	public Coupon updateStatus(UUID couponId, boolean active) {
		return couponGateway.findById(couponId).map(coupon -> {
			coupon.setActive(active);
			return couponGateway.save(coupon);
		}).orElseThrow(() -> new com.atelie.ecommerce.domain.exception.NotFoundException("Cupom não encontrado."));
	}

	@Transactional
	public void delete(UUID couponId) {
		if (couponGateway.existsById(couponId)) {
			couponGateway.deleteById(couponId);
		} else {
			throw new com.atelie.ecommerce.domain.exception.NotFoundException("Cupom não encontrado.");
		}
	}

	/**
	 * Returns the coupons currently REDEEMABLE by the user (the "Cupons e Benefícios" page).
	 * The gateway query only filters by ownership/visibility, so the user could still see
	 * coupons that are already exhausted for them (per-user limit reached), globally
	 * exhausted (usedCount >= usageLimit) or expired. This method discards those cases so
	 * a coupon that the user already redeemed up to usageLimitPerUser disappears from the
	 * page after the order is paid.
	 *
	 * @param userId   authenticated user
	 * @param pageable paging requested by the caller
	 * @return page of coupons the user can still apply at checkout
	 */
	@Transactional(readOnly = true)
	public Page<Coupon> getMyCoupons(UUID userId, Pageable pageable) {
		Page<Coupon> candidates = couponGateway.findMyCoupons(userId, pageable);
		LocalDateTime currentMoment = LocalDateTime.now();
		List<Coupon> redeemable = candidates.getContent().stream()
				.filter(coupon -> isStillRedeemableBy(coupon, userId, currentMoment))
				.collect(java.util.stream.Collectors.toList());
		return new PageImpl<>(redeemable, pageable, redeemable.size());
	}

	/**
	 * Mirrors the rules of validateRegularCoupon that the user can verify upfront
	 * (without a cart): expiry, global usage cap, per-user usage cap and creator
	 * anti self-purchase. cartTotal-dependent rules (min purchase, product
	 * restriction) are NOT checked here — they still gate redemption at checkout.
	 */
	private boolean isStillRedeemableBy(Coupon coupon, UUID userId, LocalDateTime currentMoment) {
		if (coupon.getEndDate() != null && coupon.getEndDate().isBefore(currentMoment)) {
			return false;
		}
		if (coupon.getUsageLimit() != null
				&& (coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) >= coupon.getUsageLimit()) {
			return false;
		}
		if (coupon.getOwnerId() != null && userId != null && coupon.getOwnerId().equals(userId)) {
			return false;
		}
		if (coupon.getUsageLimitPerUser() != null && coupon.getUsageLimitPerUser() > 0 && userId != null) {
			int used = couponUserUsageGateway.getUsageCount(coupon.getId(), userId);
			if (used >= coupon.getUsageLimitPerUser()) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Validates coupon value against business rules.
	 * PERCENTAGE: value must be > 0 and <= 25
	 * FIXED: value must be > 0 and <= 15
	 *
	 * @param coupon the coupon to validate
	 * @throws IllegalArgumentException if value violates business rules
	 */
    private void validateCouponValue(Coupon coupon) {
        if (coupon.getValue() == null || coupon.getValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor do cupom deve ser maior que zero.");
        }

        if (coupon.getType() == Coupon.CouponType.PERCENTAGE
                && coupon.getValue().compareTo(CouponDiscountPolicy.MAX_COUPON_PERCENT) > 0) {
            throw new IllegalArgumentException("Desconto máximo permitido é 25%");
        }

        if (coupon.getType() == Coupon.CouponType.FIXED
                && coupon.getValue().compareTo(CouponDiscountPolicy.MAX_COUPON_FIXED_BRL) > 0) {
            throw new IllegalArgumentException("Valor fixo máximo permitido é R$ 15,00");
        }
    }

    /**
     * Validates a coupon code against all business rules (original 4-arg signature).
     * Assumes non-PIX payment method (no PIX discount considered in cap).
     *
     * @param code           the coupon code
     * @param userId         the user attempting to use the coupon
     * @param cartTotal      the product subtotal (before shipping)
     * @param cartProductIds product IDs in the cart (for product-restricted coupons)
     * @return validation result with discount amount or rejection message
     */
    public CouponValidationResult validate(String code, UUID userId, BigDecimal cartTotal,
            List<String> cartProductIds) {
        return validate(code, userId, cartTotal, cartProductIds, null);
    }

    /**
     * Validates a coupon code against all business rules including the
     * total discount cap (30% of subtotal when PIX, 25% otherwise).
     * <p>
     * This is the primary entry point for checkout flows. The paymentMethod
     * determines whether the PIX 5% discount factors into the cap calculation.
     * If the coupon discount alone would exceed the cap, the coupon is rejected
     * with a clear message — preventing the FRETE15-style divergence where
     * the frontend shows one total but the backend charges another.
     * </p>
     *
     * @param code           the coupon code
     * @param userId         the user attempting to use the coupon
     * @param cartTotal      the product subtotal (before shipping)
     * @param cartProductIds product IDs in the cart (for product-restricted coupons)
     * @param paymentMethod  the payment method ("pix", "card", etc.) — null treated as non-PIX
     * @return validation result with discount amount or rejection message
     */
    public CouponValidationResult validate(String code, UUID userId, BigDecimal cartTotal,
            List<String> cartProductIds, String paymentMethod) {
        return validate(code, userId, null, cartTotal, cartProductIds, paymentMethod);
    }

    /**
     * Canonical validation including the checkout e-mail as identity fallback
     * for guest checkouts. A visitor without an account is identified by the
     * e-mail typed at checkout: the per-user limit ("usage limit per user",
     * usually 1x) is enforced against that e-mail, exactly like the account
     * behavior. Exclusive/affiliate coupons still require an account.
     *
     * @param code           the coupon code
     * @param userId         the account attempting to use the coupon (null for guest)
     * @param customerEmail  e-mail typed at checkout (null when unknown)
     * @param cartTotal      the product subtotal (before shipping)
     * @param cartProductIds product IDs in the cart (for product-restricted coupons)
     * @param paymentMethod  the payment method ("pix", "card", etc.) — null treated as non-PIX
     * @return validation result with discount amount or rejection message
     */
    public CouponValidationResult validate(String code, UUID userId, String customerEmail, BigDecimal cartTotal,
            List<String> cartProductIds, String paymentMethod) {
        String normalized = normalizeCode(code);
        Optional<Coupon> regularCoupon = couponGateway.findByCode(normalized);

        if (regularCoupon.isPresent()) {
            return validateRegularCoupon(regularCoupon.get(), userId, customerEmail, cartTotal, cartProductIds,
                    paymentMethod);
        }

        // Fallback: check affiliate coupons
        return affiliateCouponService.validate(normalized, userId, cartTotal);
    }

    /**
     * Validates a regular coupon from the coupons table.
     * Includes the total discount cap check: if the coupon discount alone
     * exceeds the maximum allowed percentage of the subtotal, the coupon
     * is rejected immediately — preventing over-discount scenarios.
     *
     * @param coupon         the coupon entity from the database
     * @param userId         the account attempting to use the coupon (null for guest)
     * @param customerEmail  e-mail typed at checkout (identity fallback for guest)
     * @param cartTotal      the product subtotal (before shipping)
     * @param cartProductIds product IDs in the cart (for product-restricted coupons)
     * @param paymentMethod  the payment method ("pix", "card", etc.) — null treated as non-PIX
     * @return validation result with discount amount or rejection message
     */
    private CouponValidationResult validateRegularCoupon(Coupon coupon, UUID userId, String customerEmail,
            BigDecimal cartTotal, List<String> cartProductIds, String paymentMethod) {

		// 1. Expiry
		if (coupon.getEndDate() != null && coupon.getEndDate().isBefore(LocalDateTime.now())) {
			return CouponValidationResult.invalid("Este cupom expirou.");
		}

		// 2. Total Usage Limit
		if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
			return CouponValidationResult.invalid("Este cupom atingiu o limite de uso.");
		}

		// 3. Min Purchase
		if (coupon.getMinPurchaseValue() != null && cartTotal.compareTo(coupon.getMinPurchaseValue()) < 0) {
			return CouponValidationResult.invalid("Valor mínimo para este cupom: R$ " + coupon.getMinPurchaseValue());
		}

		// 4. Public vs Exclusive (isPublic)
		// Null-safe for guests: an accountless visitor never owns the coupon,
		// so the exclusive coupon is politely rejected instead of crashing (NPE).
		if (Boolean.FALSE.equals(coupon.getIsPublic())) {
			if (coupon.getOwnerId() == null || userId == null || !userId.equals(coupon.getOwnerId())) {
				return CouponValidationResult.invalid("Este cupom é exclusivo.");
			}
		}

		// 4.1 Anti auto-compra: Creator não pode usar próprio cupom
		if (coupon.getOwnerId() != null && userId != null && coupon.getOwnerId().equals(userId)) {
			return CouponValidationResult.invalid("Criadores não podem usar seus próprios cupons.");
		}

		// 5. Subscription requirement
		if (Boolean.TRUE.equals(coupon.getRequiresSubscription())) {
			boolean hasActiveSubscription = subscriptionValidationService.hasActiveSubscription(userId);
			if (!hasActiveSubscription) {
				return CouponValidationResult.invalid("Este cupom requer assinatura ativa.");
			}
		}

		// 6. Per-user usage limit — enforced by ANY identity (account id or checkout
		// e-mail): a guest with the same e-mail as an earlier redemption is the
		// same person, so the limit applies exactly like for accounts. The
		// e-mail-aware counting is only used when a checkout e-mail is present,
		// keeping the legacy account-only path untouched.
		if (coupon.getUsageLimitPerUser() != null && coupon.getUsageLimitPerUser() > 0) {
			int userUsageCount = hasCheckoutEmail(customerEmail)
					? couponUserUsageGateway.getUsageCount(coupon.getId(), userId,
							normalizeEmail(customerEmail))
					: couponUserUsageGateway.getUsageCount(coupon.getId(), userId);
			if (userUsageCount >= coupon.getUsageLimitPerUser()) {
				return CouponValidationResult.invalid("Você atingiu o limite de uso deste cupom.");
			}
		}

		// 7. Product Restrictions
		List<UUID> validIds = coupon.getValidProductIds();
		if (validIds != null && !validIds.isEmpty()) {
			if (cartProductIds == null || cartProductIds.isEmpty()) {
				return CouponValidationResult.invalid("Este cupom é válido apenas para produtos específicos.");
			}

			Set<UUID> resolvedProductIds = new HashSet<>();
			for (String idStr : cartProductIds) {
				try {
					UUID rawId = UUID.fromString(idStr);
					resolvedProductIds.add(rawId);
	    variantRepository.findById(rawId).ifPresent(productVariant -> {
		if (productVariant.getProductId() != null) {
		    resolvedProductIds.add(productVariant.getProductId());
		}
					});
				} catch (Exception ignored) {
				}
			}

			boolean hasValidProduct = resolvedProductIds.stream().anyMatch(validIds::contains);
			if (!hasValidProduct) {
				return CouponValidationResult.invalid("Este cupom não é válido para os produtos no seu carrinho.");
			}
		}

        // 8. Total discount cap — rejects coupon if discount exceeds
        // the maximum allowed percentage of subtotal (25% non-PIX, 30% with PIX).
        // This prevents the FRETE15-style divergence where the frontend shows
        // one total but the backend truncates and charges another.
        BigDecimal discountAmount = calculateDiscount(coupon, cartTotal);
        boolean pixEligible = "pix".equalsIgnoreCase(paymentMethod);
        BigDecimal effectiveCap = CouponDiscountPolicy.calculateEffectiveCap(cartTotal, pixEligible);
        if (discountAmount.compareTo(effectiveCap) > 0) {
            String capLabel = CouponDiscountPolicy.formatCapPercent(pixEligible);
            return CouponValidationResult.invalid(
                    "Desconto excede o limite máximo de " + capLabel + " do subtotal.");
        }

        return CouponValidationResult.valid(coupon, discountAmount);
    }

	private BigDecimal calculateDiscount(Coupon coupon, BigDecimal cartTotal) {
		if (Coupon.CouponType.FIXED.equals(coupon.getType())) {
			return coupon.getValue().min(cartTotal);
		} else if (Coupon.CouponType.PERCENTAGE.equals(coupon.getType())) {
			return cartTotal.multiply(coupon.getValue()).divide(new BigDecimal("100"), 2,
					java.math.RoundingMode.HALF_UP);
		}
		return BigDecimal.ZERO;
	}

@Transactional
public void incrementUsage(String code, UUID userId) {
String normalized = normalizeCode(code);
Optional<Coupon> regularCoupon = couponGateway.findByCode(normalized);
if (regularCoupon.isPresent()) {
Coupon coupon = regularCoupon.get();
coupon.setUsedCount((coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) + 1);
couponGateway.save(coupon);

if (userId != null) {
couponUserUsageGateway.incrementUsage(coupon.getId(), userId);
}
} else {
// Fallback: increment affiliate coupon usage
affiliateCouponService.incrementUsage(normalized, userId, null);
}
}

/**
 * Order-aware overload: persists the coupon usage event tied to the order that consumed it.
 * Required by the production approval flow because coupon_usages.order_id is NOT NULL —
 * calling the 2-arg variant in production triggers HTTP 409 (DataIntegrityViolation).
 */
@Transactional
public void incrementUsage(String code, UUID userId, UUID orderId) {
String normalized = normalizeCode(code);
Optional<Coupon> regularCoupon = couponGateway.findByCode(normalized);
if (regularCoupon.isPresent()) {
Coupon coupon = regularCoupon.get();
coupon.setUsedCount((coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) + 1);
couponGateway.save(coupon);

if (userId != null) {
couponUserUsageGateway.incrementUsage(coupon.getId(), userId, orderId);
}
} else {
// Fallback: increment affiliate coupon usage
affiliateCouponService.incrementUsage(normalized, userId, orderId);
}
}

/**
 * Canonical approval flow: records the coupon usage with the full identity —
 * account id when logged and ALWAYS the checkout e-mail when available. For
 * guest orders (no account) the e-mail alone is recorded, which is what makes
 * the per-user limit enforceable for visitors. The global counter increments
 * in every case.
 *
 * @param code   coupon code consumed by the order
 * @param userId account that made the order (null for guest)
 * @param orderId order that consumed the coupon
 * @param customerEmail e-mail typed at checkout (nullable)
 */
@Transactional
public void incrementUsage(String code, UUID userId, UUID orderId, String customerEmail) {
String normalized = normalizeCode(code);
Optional<Coupon> regularCoupon = couponGateway.findByCode(normalized);
if (regularCoupon.isPresent()) {
Coupon coupon = regularCoupon.get();
coupon.setUsedCount((coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) + 1);
couponGateway.save(coupon);

boolean hasEmail = hasCheckoutEmail(customerEmail);
if (userId != null && hasEmail) {
couponUserUsageGateway.incrementUsage(coupon.getId(), userId, orderId, customerEmail);
} else if (userId != null) {
// legacy path: account without checkout e-mail
couponUserUsageGateway.incrementUsage(coupon.getId(), userId, orderId);
} else if (hasEmail) {
// guest checkout: the checkout e-mail is the usage identity
couponUserUsageGateway.incrementUsage(coupon.getId(), null, orderId, customerEmail);
}
} else {
// Fallback: increment affiliate coupon usage
affiliateCouponService.incrementUsage(normalized, userId, orderId);
}
}

@Transactional
public void decrementUsage(String code, UUID userId) {
decrementUsage(code, userId, null);
}

/**
 * Releases one redemption after refund/cancel, matching the identity the
 * usage was recorded with: account id, checkout e-mail, or both.
 *
 * @param code   coupon code to release
 * @param userId account that made the order (null for guest)
 * @param customerEmail e-mail typed at checkout (nullable)
 */
@Transactional
public void decrementUsage(String code, UUID userId, String customerEmail) {
String normalized = normalizeCode(code);
Optional<Coupon> regularCoupon = couponGateway.findByCode(normalized);
if (regularCoupon.isPresent()) {
Coupon coupon = regularCoupon.get();
if (coupon.getUsedCount() != null && coupon.getUsedCount() > 0) {
coupon.setUsedCount(coupon.getUsedCount() - 1);
couponGateway.save(coupon);
}

if (hasCheckoutEmail(customerEmail)) {
couponUserUsageGateway.decrementUsage(coupon.getId(), userId, customerEmail);
} else if (userId != null) {
// legacy path: account without checkout e-mail
couponUserUsageGateway.decrementUsage(coupon.getId(), userId);
}
} else {
// Fallback: decrement affiliate coupon usage
affiliateCouponService.decrementUsage(normalized, userId);
}
}

/**
 * Tells whether a checkout e-mail was informed and is usable as identity.
 * Blank e-mails are ignored so legacy calls are never affected.
 * @param customerEmail e-mail typed at checkout
 * @return true when the e-mail is present and non-blank
 */
private boolean hasCheckoutEmail(String customerEmail) {
return customerEmail != null && !customerEmail.isBlank();
}

/**
 * Normalizes an e-mail for identity comparison: trims and lowercases,
 * returning null for blank input so blank e-mails are never counted.
 * @param email raw e-mail typed at checkout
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
