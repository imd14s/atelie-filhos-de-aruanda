package com.atelie.ecommerce.domain.subscription.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Modelo de Domínio Completo para Assinaturas de Clubes (CP-1.5).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {
    private UUID id;
    private UUID userId;
    private UUID planId;
    private String planName;
    private String status;
    private String frequency;
    private BigDecimal totalPrice;
    private LocalDateTime nextBillingAt;
    private LocalDateTime createdAt;
    private List<SubscriptionItem> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscriptionItem {
        private UUID productId;
        private String productName;
        private int quantity;
        private BigDecimal unitPrice;
    }
}
