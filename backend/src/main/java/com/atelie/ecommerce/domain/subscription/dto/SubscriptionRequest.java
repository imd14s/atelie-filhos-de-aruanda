package com.atelie.ecommerce.domain.subscription.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record SubscriptionRequest(
    UUID planId,
    String frequency,
    String cardToken,
    UUID shippingAddressId,
    ArrayList<SubscriptionItem> items
) {
    public record SubscriptionItem(
        UUID productId,
        Integer quantity
    ) {}

    public static SubscriptionRequest fromApiRequest(com.atelie.ecommerce.api.subscription.dto.SubscriptionRequestDTO api) {
        ArrayList<SubscriptionItem> itemsList = new ArrayList<>();
        if (api.items() != null) {
            for (var item : api.items()) {
                itemsList.add(new SubscriptionItem(item.productId(), item.quantity()));
            }
        }
        return new SubscriptionRequest(api.planId(), api.frequency(), api.cardToken(), api.shippingAddressId(), itemsList);
    }
}