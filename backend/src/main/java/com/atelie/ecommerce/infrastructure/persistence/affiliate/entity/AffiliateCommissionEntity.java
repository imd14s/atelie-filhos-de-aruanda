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
@Table(name = "affiliate_commissions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AffiliateCommissionEntity {

    @Id
    @Column(name = "id")
    private UUID commissionId;

	@Column(name = "affiliate_id", nullable = false)
	private UUID affiliateId;

	@Column(name = "order_id", nullable = false)
	private UUID orderId;

	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal value;

	@Column(nullable = false)
	private String status;

	@Column(name = "available_at")
	private LocalDateTime availableAt;

	@Column(name = "paid_at")
	private LocalDateTime paidAt;

	@Column(name = "cancelled_at")
	private LocalDateTime cancelledAt;

	@Column(name = "cancellation_reason")
	private String cancellationReason;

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
        return commissionId;
    }

    public void setId(UUID commissionId) {
        this.commissionId = commissionId;
    }
}
