package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "subscription_plan_templates")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(exclude = {"preSelectedProductIds", "availableFrequencies"})
public class SubscriptionPlanTemplateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlanEntity plan;

    @Column(name = "min_products")
    @Builder.Default
    private Integer minProducts = 1;

    @Column(name = "max_products")
    @Builder.Default
    private Integer maxProducts = 10;

    @Column(name = "base_price")
    private BigDecimal basePrice;

    @Column(name = "pre_selected_product_ids", columnDefinition = "TEXT")
    private String preSelectedProductIds;

    @Column(name = "available_frequencies", columnDefinition = "TEXT")
    private String availableFrequencies;

    @Column(name = "allow_customization")
    @Builder.Default
    private Boolean allowCustomization = true;

    @Column(name = "require_approval")
    @Builder.Default
    private Boolean requireApproval = false;

    @Column(name = "description")
    private String description;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (id == null) id = UUID.randomUUID();
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (active == null) active = true;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
