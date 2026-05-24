package com.atelie.ecommerce.infrastructure.persistence.affiliate.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * JPA entity for the {@code affiliate_coupons} table.
 * Self-contained coupon for affiliates — does NOT reference the {@code coupons} table.
 */
@Entity
@Table(name = "affiliate_coupons")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AffiliateCouponEntity {

@Id
@Column(name = "id")
private UUID id;

@Column(name = "affiliate_id", nullable = false)
private UUID affiliateId;

@Column(name = "code", nullable = false, unique = true, length = 100)
private String code;

@Column(name = "discount_percentage", nullable = false, precision = 5, scale = 2)
private BigDecimal discountPercentage;

@Column(name = "active", nullable = false)
private Boolean active;

@Column(name = "used_count", nullable = false)
private Integer usedCount;

@Column(name = "usage_limit_per_user")
private Integer usageLimitPerUser;

@Column(name = "created_at", nullable = false)
private LocalDateTime createdAt;

@Column(name = "updated_at", nullable = false)
private LocalDateTime updatedAt;

@PrePersist
protected void onCreate() {
if (createdAt == null)
createdAt = LocalDateTime.now();
if (updatedAt == null)
updatedAt = LocalDateTime.now();
if (active == null)
active = true;
if (usedCount == null)
usedCount = 0;
}

@PreUpdate
protected void onUpdate() {
updatedAt = LocalDateTime.now();
}
}
