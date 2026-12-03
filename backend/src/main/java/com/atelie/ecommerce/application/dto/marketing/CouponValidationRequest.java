package com.atelie.ecommerce.application.dto.marketing;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * DTO for coupon validation requests. The paymentMethod field is optional —
 * when provided (e.g. "pix"), it determines whether the 30% combined cap
 * (coupon + PIX) or the 25% coupon-only cap applies. The customerEmail field
 * is optional and carries the checkout e-mail of GUEST checkouts: it is the
 * identity that enforces the per-user limit for accountless purchases.
 * @param code          the coupon code to validate
 * @param total         the cart subtotal (before shipping)
 * @param items         product IDs in the cart (for product-restricted coupons)
 * @param paymentMethod the payment method ("pix", "card", etc.) — null treated as non-PIX
 * @param customerEmail checkout e-mail for guest validation (null when logged)
 */
public record CouponValidationRequest(
        @NotBlank(message = "Código do cupom é obrigatório") String code,
        @NotNull(message = "Total da compra é obrigatório") BigDecimal total,
        List<String> items,
        String paymentMethod,
        String customerEmail) {

    /**
     * Legacy convenience constructor without the guest checkout e-mail.
     * Keeps existing callers (logged flows) unchanged.
     */
    public CouponValidationRequest(String code, BigDecimal total, List<String> items, String paymentMethod) {
        this(code, total, items, paymentMethod, null);
    }
}
