package com.atelie.ecommerce.application.dto.marketing;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * DTO for coupon validation requests. The paymentMethod field is optional —
 * when provided (e.g. "pix"), it determines whether the 28.75% combined cap
 * (coupon + PIX) or the 25% coupon-only cap applies.
 * @param code          the coupon code to validate
 * @param total         the cart subtotal (before shipping)
 * @param items         product IDs in the cart (for product-restricted coupons)
 * @param paymentMethod the payment method ("pix", "card", etc.) — null treated as non-PIX
 */
public record CouponValidationRequest(
        @NotBlank(message = "Código do cupom é obrigatório") String code,
        @NotNull(message = "Total da compra é obrigatório") BigDecimal total,
        List<String> items,
        String paymentMethod) {
}
