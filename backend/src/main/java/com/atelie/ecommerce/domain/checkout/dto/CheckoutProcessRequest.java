package com.atelie.ecommerce.domain.checkout.dto;

import java.math.BigDecimal;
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

    public static CheckoutProcessRequest fromApiRequest(com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest api) {
        List<CheckoutItem> items = api.items().stream()
            .map(item -> new CheckoutItem(item.productId(), item.variantId(), item.quantity()))
            .toList();

        CheckoutShipping shipping = null;
        if (api.shipping() != null) {
            var s = api.shipping();
            shipping = new CheckoutShipping(
                s.street(), s.number(), s.complement(), s.neighborhood(),
                s.city(), s.state(), s.zipCode(), s.price(), s.serviceId()
            );
        }

        return new CheckoutProcessRequest(
            api.customerName(),
            api.customerEmail(),
            api.paymentMethod(),
            api.paymentMethodId(),
            api.paymentToken(),
            api.cardId(),
            api.customerDocument(),
            api.customerDocumentType(),
            api.customerPhone(),
            api.installments(),
            items,
            shipping,
            api.couponCode(),
            api.discount(),
            api.saveCard(),
            api.issuerId(),
            api.deviceId(),
            api.utm_source(),
            api.utm_medium(),
            api.utm_campaign(),
            api.securityCode()
        );
    }
}