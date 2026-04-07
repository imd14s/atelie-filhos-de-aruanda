package com.atelie.ecommerce.domain.subscription.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record SubscriptionRequest(
    UUID planId,
    String frequency,
    String cardToken,
    UUID shippingAddressId,
    Boolean useDynamicAddress,
    ArrayList<SubscriptionItem> items
) {
    public record SubscriptionItem(
        UUID productId,
        Integer quantity
    ) {}

    public static SubscriptionRequest create(UUID planId, String frequency, String cardToken, 
        UUID shippingAddressId, Boolean useDynamicAddress, ArrayList<SubscriptionItem> items) {
        return new SubscriptionRequest(planId, frequency, cardToken, shippingAddressId, useDynamicAddress, items);
    }
}