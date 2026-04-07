package com.atelie.ecommerce.infrastructure.persistence.subscription.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "subscription_coupons")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionCouponEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subscription_id", nullable = false)
    private SubscriptionEntity subscription;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(name = "discount_percentage")
    @Builder.Default
    private BigDecimal discountPercentage = BigDecimal.ZERO;

    @Column(name = "discount_fixed")
    @Builder.Default
    private BigDecimal discountFixed = BigDecimal.ZERO;

    @Column(name = "validity_days")
    @Builder.Default
    private Integer validityDays = 30;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "usage_count")
    @Builder.Default
    private Integer usageCount = 0;

    @Column(name = "max_usage_count")
    @Builder.Default
    private Integer maxUsageCount = 1;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (id == null) id = UUID.randomUUID();
        createdAt = LocalDateTime.now();
        if (active == null) active = true;
        if (usageCount == null) usageCount = 0;
        if (validityDays != null && validityDays > 0 && expiresAt == null) {
            expiresAt = createdAt.plusDays(validityDays);
        }
    }

    public boolean isValid() {
        if (!active) return false;
        if (maxUsageCount != null && usageCount >= maxUsageCount) return false;
        if (expiresAt != null && LocalDateTime.now().isAfter(expiresAt)) return false;
        return true;
    }

    public void markAsUsed() {
        this.usageCount = (this.usageCount == null ? 0 : this.usageCount) + 1;
        this.usedAt = LocalDateTime.now();
    }
}