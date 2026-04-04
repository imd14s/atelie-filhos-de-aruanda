package com.atelie.ecommerce.domain.order.dto;

import java.math.BigDecimal;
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
    String shippingCarrierId,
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

    public static CreateOrderRequest fromApiRequest(com.atelie.ecommerce.api.order.dto.CreateOrderRequest api) {
        List<OrderItem> items = api.items().stream()
            .map(item -> new OrderItem(item.productId(), item.variantId(), item.quantity()))
            .toList();

        return new CreateOrderRequest(
            api.source(),
            api.externalId(),
            api.customerName(),
            api.customerEmail(),
            items,
            api.shippingStreet(),
            api.shippingNumber(),
            api.shippingComplement(),
            api.shippingNeighborhood(),
            api.shippingCity(),
            api.shippingState(),
            api.shippingZipCode(),
            api.shippingCost(),
            api.shippingServiceId(),
            api.shippingProvider(),
            api.paymentMethod(),
            api.discount(),
            api.couponCode(),
            api.userId(),
            api.utmSource(),
            api.utmMedium(),
            api.utmCampaign(),
            api.customerDocument(),
            api.customerPhone(),
            api.installments()
        );
    }
}