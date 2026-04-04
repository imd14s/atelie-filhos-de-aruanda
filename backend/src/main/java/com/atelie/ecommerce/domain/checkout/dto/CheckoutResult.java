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

    public static CheckoutResult fromApiResponse(com.atelie.ecommerce.api.checkout.dto.CheckoutResponse api) {
        PaymentInfo paymentInfo = null;
        if (api.payment() != null) {
            var p = api.payment();
            var meta = p.metadata();
            paymentInfo = new PaymentInfo(
                p.status(),
                p.provider(),
                meta != null ? meta.externalId() : null,
                meta != null ? meta.qrCode() : null,
                meta != null ? meta.qrCodeBase64() : null,
                meta != null && meta.card() != null ? meta.card().lastFourDigits() : null,
                null,
                null
            );
        }
        return new CheckoutResult(api.orderId(), api.status(), paymentInfo);
    }
}