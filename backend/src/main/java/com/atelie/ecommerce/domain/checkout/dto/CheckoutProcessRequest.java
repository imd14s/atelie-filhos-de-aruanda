package com.atelie.ecommerce.domain.checkout.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record CheckoutProcessRequest(
    String customerName,
    String customerEmail,
    String paymentMethod,
    String paymentMethodId,
    String paymentToken,
    String cardId,
    String customerDocument,
    String customerDocumentType,
    String customerPhone,
    Integer installments,
    List<CheckoutItem> items,
    CheckoutShipping shipping,
    String couponCode,
    BigDecimal discount,
    Boolean saveCard,
    String issuerId,
    String deviceId,
    String utmSource,
    String utmMedium,
    String utmCampaign,
    String securityCode
) {
    public record CheckoutItem(
        UUID productId,
        UUID variantId,
        Integer quantity
    ) {}

    public record CheckoutShipping(
        String street,
        String number,
        String complement,
        String neighborhood,
        String city,
        String state,
        String zipCode,
        BigDecimal price,
        String serviceId
    ) {}

    public static CheckoutProcessRequest create(
        String customerName, String customerEmail, String paymentMethod,
        String paymentMethodId, String paymentToken, String cardId,
        String customerDocument, String customerDocumentType, String customerPhone,
        Integer installments, List<CheckoutItem> items, CheckoutShipping shipping,
        String couponCode, BigDecimal discount, Boolean saveCard,
        String issuerId, String deviceId, String utmSource, String utmMedium,
        String utmCampaign, String securityCode
    ) {
        return new CheckoutProcessRequest(
            customerName, customerEmail, paymentMethod, paymentMethodId,
            paymentToken, cardId, customerDocument, customerDocumentType,
            customerPhone, installments, items, shipping, couponCode,
            discount, saveCard, issuerId, deviceId, utmSource, utmMedium,
            utmCampaign, securityCode
        );
    }
}