package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "subscription_customizations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(exclude = {"selectedProductIds"})
public class SubscriptionCustomizationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = false)
    private SubscriptionPlanTemplateEntity template;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlanEntity plan;

    @Column(name = "selected_product_ids", columnDefinition = "TEXT")
    private String selectedProductIds;

    @Column(name = "frequency")
    private String frequency;

    @Column(name = "quantity")
    @Builder.Default
    private Integer quantity = 1;

    @Column(name = "calculated_total")
    private BigDecimal calculatedTotal;

    @Column(name = "base_price")
    private BigDecimal basePrice;

    @Column(name = "discount_amount")
    private BigDecimal discountAmount;

    @Column(name = "shipping_cost")
    private BigDecimal shippingCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    @Builder.Default
    private SubscriptionCustomizationStatus status = SubscriptionCustomizationStatus.DRAFT;

    @Column(name = "notes")
    private String notes;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (id == null) id = UUID.randomUUID();
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) status = SubscriptionCustomizationStatus.DRAFT;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum SubscriptionCustomizationStatus {
        DRAFT,
        CONFIRMED,
        ACTIVE,
        CANCELLED
    }
}
