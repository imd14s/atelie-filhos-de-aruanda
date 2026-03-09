package com.atelie.ecommerce.api.marketing.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ProductViewHistoryResponse(
        UUID userId,
        UUID productId,
        LocalDateTime viewedAt
) {
}
