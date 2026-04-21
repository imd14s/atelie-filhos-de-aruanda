package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;




public record ProductViewHistoryResponse(
        UUID userId,
        UUID productId,
        ProductResponse product,
        LocalDateTime viewedAt
) {
}
