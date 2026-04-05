package com.atelie.ecommerce.domain.checkout.dto;

import java.util.UUID;

public record CheckoutResult(
    UUID orderId,
    String orderStatus,
    PaymentInfo payment
) {
    public record PaymentInfo(
        String status,
        String provider,
        String externalId,
        String qrCode,
        String qrCodeUrl,
        String cardLastDigits,
        String cardBrand,
        Integer installments
    ) {}
}