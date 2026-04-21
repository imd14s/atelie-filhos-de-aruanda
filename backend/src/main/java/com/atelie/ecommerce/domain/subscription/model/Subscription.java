package com.atelie.ecommerce.domain.subscription.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private LocalDateTime currentPeriodStart;
    private LocalDateTime currentPeriodEnd;
    private Boolean cancelAtPeriodEnd;
    private LocalDateTime cancelledAt;
    private String paymentStatus;
    private String mercadoPagoSubscriptionId;
    private UUID shippingAddressId;
    private Boolean useDynamicAddress;
    private List<SubscriptionItem> items;
    private SubscriptionShippingConfig shippingConfig;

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

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscriptionShippingConfig {
        private UUID id;
        private Boolean adminPaysShipping;
        private BigDecimal shippingCost;
        private Boolean includeInTotal;
        private String shippingProvider;
        private String shippingServiceId;
        private String trackingCode;
        private String labelUrl;
        private Integer estimatedDeliveryDays;
    }
}