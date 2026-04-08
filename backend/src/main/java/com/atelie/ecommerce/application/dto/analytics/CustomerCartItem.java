package com.atelie.ecommerce.application.dto.analytics;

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
