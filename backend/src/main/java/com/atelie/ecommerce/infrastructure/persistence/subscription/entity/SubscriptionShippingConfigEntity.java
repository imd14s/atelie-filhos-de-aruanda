package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "subscription_shipping_configs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionShippingConfigEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subscription_id", nullable = false, unique = true)
    private SubscriptionEntity subscription;

    @Column(name = "admin_pays_shipping")
    @Builder.Default
    private Boolean adminPaysShipping = false;

    @Column(name = "shipping_cost")
    @Builder.Default
    private BigDecimal shippingCost = BigDecimal.ZERO;

    @Column(name = "include_in_total")
    @Builder.Default
    private Boolean includeInTotal = true;

    @Column(name = "shipping_provider")
    private String shippingProvider;

    @Column(name = "shipping_service_id")
    private String shippingServiceId;

    @Column(name = "tracking_code")
    private String trackingCode;

    @Column(name = "label_url")
    private String labelUrl;

    @Column(name = "estimated_delivery_days")
    private Integer estimatedDeliveryDays;

    @Column(name = "created_at")
    private java.time.LocalDateTime createdAt;

    @Column(name = "updated_at")
    private java.time.LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = java.time.LocalDateTime.now();
        updatedAt = java.time.LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = java.time.LocalDateTime.now();
    }
}