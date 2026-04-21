package com.atelie.ecommerce.application.dto.marketing;

import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;
import java.time.LocalDateTime;
import java.util.UUID;




public record ProductViewHistoryResponse(
        UUID userId,
        UUID productId,
        ProductResponse product,
        LocalDateTime viewedAt
) {
}
