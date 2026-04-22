package com.atelie.ecommerce.domain.analytics.model;


import java.math.BigDecimal;
import java.util.UUID;
public record CustomerCartItem(
        UUID productId,
        String name,
        int quantity,
        BigDecimal price,
        String variantName,
        String imageUrl
) {}