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

@Entity
@Table(name = "affiliate_coupons")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AffiliateCouponEntity {

    @Id
    @Column(name = "id")
    private UUID couponAffiliateId;

	@Column(name = "affiliate_id", nullable = false)
	private UUID affiliateId;

	@Column(name = "coupon_id", nullable = false)
	private UUID couponId;

	@Column(name = "discount_percentage", nullable = false, precision = 5, scale = 2)
	private BigDecimal discountPercentage;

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
	}

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Compatibility getters/setters
    public UUID getId() {
        return couponAffiliateId;
    }

    public void setId(UUID couponAffiliateId) {
        this.couponAffiliateId = couponAffiliateId;
    }
}
