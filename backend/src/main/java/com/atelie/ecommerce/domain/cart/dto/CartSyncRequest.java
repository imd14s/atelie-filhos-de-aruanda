package com.atelie.ecommerce.domain.cart.dto;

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

    public static CartSyncRequest fromApiRequest(com.atelie.ecommerce.api.cart.dto.CartItemSyncRequestDTO[] items, UUID userId) {
        java.util.ArrayList<CartItem> cartItemsList = new java.util.ArrayList<>();
        if (items != null) {
            for (var item : items) {
                cartItemsList.add(new CartItem(item.id(), item.variantId(), item.quantity()));
            }
        }
        return new CartSyncRequest(userId, cartItemsList);
    }
}