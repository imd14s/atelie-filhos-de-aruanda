package com.atelie.ecommerce.api.analytics.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO para itens no carrinho de um cliente.
 */
public record CustomerCartItem(
        UUID productId,
        String name,
        int quantity,
        BigDecimal price,
        String variantName,
        String imageUrl
) {}
