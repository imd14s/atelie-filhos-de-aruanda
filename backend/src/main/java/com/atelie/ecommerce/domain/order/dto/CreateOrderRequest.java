package com.atelie.ecommerce.domain.order.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(
    String source,
    String externalId,
    String customerName,
    String customerEmail,
    List<OrderItem> items,
    String shippingStreet,
    String shippingNumber,
    String shippingComplement,
    String shippingNeighborhood,
    String shippingCity,
    String shippingState,
    String shippingZipCode,
    BigDecimal shippingCost,
    String shippingServiceId,
    String shippingProvider,
    String paymentMethod,
    BigDecimal discount,
    String couponCode,
    UUID userId,
    String utmSource,
    String utmMedium,
    String utmCampaign,
    String customerDocument,
    String customerPhone,
    Integer installments
) {
    public record OrderItem(
        UUID productId,
        UUID variantId,
        Integer quantity
    ) {}

    public static CreateOrderRequest create(
        String source, String externalId, String customerName, String customerEmail,
        List<OrderItem> items, String shippingStreet, String shippingNumber,
        String shippingComplement, String shippingNeighborhood, String shippingCity,
        String shippingState, String shippingZipCode, BigDecimal shippingCost,
        String shippingServiceId, String shippingProvider, String paymentMethod,
        BigDecimal discount, String couponCode, UUID userId, String utmSource,
        String utmMedium, String utmCampaign, String customerDocument,
        String customerPhone, Integer installments
    ) {
        return new CreateOrderRequest(
            source, externalId, customerName, customerEmail, items,
            shippingStreet, shippingNumber, shippingComplement, shippingNeighborhood,
            shippingCity, shippingState, shippingZipCode, shippingCost,
            shippingServiceId, shippingProvider, paymentMethod, discount,
            couponCode, userId, utmSource, utmMedium, utmCampaign,
            customerDocument, customerPhone, installments
        );
    }
}