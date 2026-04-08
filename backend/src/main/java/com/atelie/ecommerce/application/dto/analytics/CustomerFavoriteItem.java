package com.atelie.ecommerce.application.dto.analytics;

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
