package com.atelie.ecommerce.domain.checkout.dto;

import com.atelie.ecommerce.api.payment.dto.PaymentMetadata;
import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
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

    public com.atelie.ecommerce.api.checkout.dto.CheckoutResponse toApiResponse() {
        com.atelie.ecommerce.api.payment.dto.PaymentResponse paymentResponse = null;
        if (payment != null) {
            var cardMeta = payment.cardLastDigits() != null 
                ? new com.atelie.ecommerce.api.payment.dto.PaymentMetadata.CardMetadata(null, payment.cardLastDigits(), null, null, null) 
                : null;
            var metadata = new com.atelie.ecommerce.api.payment.dto.PaymentMetadata(
                payment.qrCode(),
                payment.qrCodeUrl(),
                null,
                payment.externalId(),
                null,
                cardMeta
            );
            paymentResponse = new com.atelie.ecommerce.api.payment.dto.PaymentResponse(
                payment.status(),
                payment.provider(),
                null,
                false,
                metadata
            );
        }
        return new com.atelie.ecommerce.api.checkout.dto.CheckoutResponse(orderId(), orderStatus(), paymentResponse);
    }
}