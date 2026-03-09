package com.atelie.ecommerce.api.marketing.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record FavoriteResponseDTO(
        UUID userId,
        UUID productId,
        String productName,
        String productImage,
        BigDecimal productPrice,
        LocalDateTime createdAt
) {
}
