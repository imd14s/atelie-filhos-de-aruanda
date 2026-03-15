package com.atelie.ecommerce.api.marketing.dto;

import com.atelie.ecommerce.api.catalog.product.dto.ProductResponse;

import java.time.LocalDateTime;
import java.util.UUID;

public record ProductViewHistoryResponse(
        UUID userId,
        UUID productId,
        ProductResponse product,
        LocalDateTime viewedAt
) {
}
