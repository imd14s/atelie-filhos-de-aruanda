package com.atelie.ecommerce.api.cart.dto;

import java.util.UUID;

public record CartItemSyncRequestDTO(
    UUID id,           // Product ID
    UUID variantId,
    Integer quantity
) {}
