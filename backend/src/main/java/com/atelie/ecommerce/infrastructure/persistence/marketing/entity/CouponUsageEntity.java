package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

/**
 * Records one redemption of a coupon. For authenticated customers the usage is
 * tracked by userId; for guest (accountless) checkouts the usage is tracked by
 * the customerEmail typed at checkout. At least one of the two identifiers is
 * always present — the application layer guarantees it (CouponService).
 */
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

	/** Account that redeemed the coupon — null for guest usages. */
	@Column(name = "user_id")
	private UUID userId;

	@Column(name = "order_id", nullable = false)
	private UUID orderId;

	/**
	 * E-mail informed at checkout. Always filled for guest usages and also kept
	 * for authenticated users so a later guest purchase with the same e-mail
	 * counts against the per-user limit.
	 */
	@Column(name = "customer_email")
	private String customerEmail;

	@Column(name = "used_at", nullable = false)
	private LocalDateTime usedAt;

	@PrePersist
	protected void onCreate() {
		if (usedAt == null)
			usedAt = LocalDateTime.now();
	}
}
