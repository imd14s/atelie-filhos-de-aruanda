package com.atelie.ecommerce.domain.analytics.model;

import java.math.BigDecimal;
import java.util.UUID;

public record CustomerFavoriteItem(
        UUID productId,
        String name,
        BigDecimal price,
        String imageUrl
) {}