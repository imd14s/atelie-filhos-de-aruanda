package com.atelie.ecommerce.infrastructure.persistence.affiliate.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA entity for the {@code affiliate_coupon_usages} table.
 * Tracks per-user usage of affiliate coupons.
 */
@Entity
@Table(name = "affiliate_coupon_usages")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AffiliateCouponUsageEntity {

@Id
@Column(name = "id")
private UUID id;

@Column(name = "affiliate_coupon_id", nullable = false)
private UUID affiliateCouponId;

@Column(name = "user_id", nullable = false)
private UUID userId;

@Column(name = "order_id", nullable = false)
private UUID orderId;

@Column(name = "used_at", nullable = false)
private LocalDateTime usedAt;
}
