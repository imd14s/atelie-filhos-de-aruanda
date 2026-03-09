package com.atelie.ecommerce.api.marketing.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record ProductSubscriptionResponse(
        UUID id,
        UUID productId,
        UUID userId,
        Integer frequencyDays,
        LocalDate nextDelivery,
        String status,
        BigDecimal price,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
