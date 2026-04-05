package com.atelie.ecommerce.domain.cart.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record CartSyncRequest(
    UUID userId,
    List<CartItem> items
) {
    public record CartItem(
        UUID id,
        UUID variantId,
        Integer quantity
    ) {}

    public static CartSyncRequest create(UUID userId, List<CartItem> items) {
        return new CartSyncRequest(userId, items != null ? items : new ArrayList<>());
    }
}