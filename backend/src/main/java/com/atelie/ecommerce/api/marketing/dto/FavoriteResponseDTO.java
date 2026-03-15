package com.atelie.ecommerce.api.marketing.dto;

import com.atelie.ecommerce.api.catalog.product.dto.ProductResponse;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record FavoriteResponseDTO(
        UUID userId,
        UUID productId,
        String productName,
        String productImage,
        BigDecimal productPrice,
        ProductResponse product,
        LocalDateTime createdAt
) {
}
