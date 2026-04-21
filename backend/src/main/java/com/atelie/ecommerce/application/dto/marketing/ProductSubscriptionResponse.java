package com.atelie.ecommerce.application.dto.marketing;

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
    public static ProductSubscriptionResponse fromDomain(com.atelie.ecommerce.domain.marketing.model.ProductSubscription domain) {
        if (domain == null) return null;
        return new ProductSubscriptionResponse(
                domain.getId(),
                domain.getProductId(),
                domain.getUserId(),
                domain.getFrequencyDays(),
                domain.getNextDelivery(),
                domain.getStatus(),
                domain.getPrice(),
                domain.getCreatedAt(),
                domain.getUpdatedAt()
        );
    }
}
