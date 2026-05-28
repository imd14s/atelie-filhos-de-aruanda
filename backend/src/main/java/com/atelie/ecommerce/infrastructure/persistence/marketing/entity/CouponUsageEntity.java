package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

@Entity
@Table(name = "coupon_usages")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponUsageEntity {

@Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID usageId;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "coupon_id", nullable = false)
	private CouponEntity coupon;

	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "order_id", nullable = false)
	private UUID orderId;

	@Column(name = "used_at", nullable = false)
	private LocalDateTime usedAt;

	@PrePersist
	protected void onCreate() {
		if (usedAt == null)
			usedAt = LocalDateTime.now();
	}
}
