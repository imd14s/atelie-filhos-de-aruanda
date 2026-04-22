package com.atelie.ecommerce.infrastructure.persistence.affiliate.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.*;

import jakarta.persistence.*;

@Entity
@Table(name = "affiliates")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AffiliateEntity {

    @Id
    @Column(name = "id")
    private UUID affiliateId;

	@Column(name = "name", nullable = false)
	private String name;

	@Column(name = "email", nullable = false)
	private String email;

	@Column(name = "user_id", nullable = false, unique = true)
	private UUID userId;

	@Column(nullable = false)
	private String status;

	@Column(nullable = false, unique = true)
	private String code;

	@Column(name = "commission_rate", nullable = false, precision = 5, scale = 2)
	private BigDecimal commissionRate;

	@Column(name = "applied_at")
	private LocalDateTime appliedAt;

	@Column(name = "approved_at")
	private LocalDateTime approvedAt;

	@Column(name = "rejected_at")
	private LocalDateTime rejectedAt;

	@Column(name = "suspended_at")
	private LocalDateTime suspendedAt;

	@Column(name = "rejection_reason")
	private String rejectionReason;

	@Column(name = "suspension_reason")
	private String suspensionReason;

	@Column(name = "bank_code")
	private String bankCode;

	@Column(name = "bank_agency")
	private String bankAgency;

	@Column(name = "bank_account")
	private String bankAccount;

	@Column(name = "bank_account_type")
	private String bankAccountType;

	@Column(name = "pix_key")
	private String pixKey;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (affiliateId == null)
            affiliateId = UUID.randomUUID();
        if (createdAt == null)
            createdAt = LocalDateTime.now();
        if (updatedAt == null)
            updatedAt = LocalDateTime.now();
    }

    // Compatibility getters/setters
    public UUID getId() {
        return affiliateId;
    }

    public void setId(UUID affiliateId) {
        this.affiliateId = affiliateId;
    }

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}
}
