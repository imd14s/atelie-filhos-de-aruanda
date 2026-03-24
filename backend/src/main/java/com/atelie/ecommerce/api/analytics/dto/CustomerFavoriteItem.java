package com.atelie.ecommerce.api.analytics.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO para itens favoritados por um cliente.
 */
public record CustomerFavoriteItem(
        UUID productId,
        String name,
        BigDecimal price,
        String imageUrl
) {}
