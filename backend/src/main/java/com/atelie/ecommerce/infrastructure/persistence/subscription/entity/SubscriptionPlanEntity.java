package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "subscription_plans")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"frequencyRules", "products"})
@EqualsAndHashCode(exclude = {"frequencyRules", "products"})
public class SubscriptionPlanEntity {

    @Id
    private UUID id;

@Column(nullable = false)
private String type; // FIXED, CUSTOM, CUSTOMIZABLE

@Builder.Default
@Column(name = "content_type")
private String contentType = "PRODUCTS_ONLY"; // PRODUCTS_ONLY, COUPONS_ONLY, PRODUCTS_AND_COUPONS

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "detailed_description", columnDefinition = "TEXT")
    private String detailedDescription;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "base_price")
    private BigDecimal basePrice;

    @Builder.Default
    @Column(name = "min_products")
    private Integer minProducts = 1;

    @Builder.Default
    @Column(name = "max_products")
    private Integer maxProducts = 10;

    @Builder.Default
    @Column(name = "is_coupon_pack")
    private Boolean isCouponPack = false;

    @Builder.Default
    @Column(name = "coupon_bundle_count")
    private Integer couponBundleCount = 0;

    @Builder.Default
    @Column(name = "coupon_discount_percentage")
    private BigDecimal couponDiscountPercentage = BigDecimal.ZERO;

    @Builder.Default
    @Column(name = "coupon_validity_days")
    private Integer couponValidityDays = 0;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;

    @Builder.Default
    @org.hibernate.annotations.BatchSize(size = 20)
    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SubscriptionFrequencyRuleEntity> frequencyRules = new ArrayList<>();

    @Builder.Default
    @org.hibernate.annotations.BatchSize(size = 20)
    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SubscriptionPlanProductEntity> products = new ArrayList<>();

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (id == null)
            id = UUID.randomUUID();
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (active == null)
            active = true;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
