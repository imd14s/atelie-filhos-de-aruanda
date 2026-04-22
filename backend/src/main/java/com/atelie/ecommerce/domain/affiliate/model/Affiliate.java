package com.atelie.ecommerce.domain.affiliate.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Affiliate entity representing a content affiliate in the affiliate program.
 *
 * <p>
 * A Affiliate is a user who can generate unique discount coupons and earn
 * commissions on sales made through their affiliate code.
 *
 * <p>
 * Business Rules:
 *
 * <ul>
 * <li>Each user can only be one affiliate
 * <li>Commission rate must be between 0% and 50%
 * <li>Affiliate code must be unique across the system
 * <li>Status transitions follow a specific state machine
 * </ul>
 *
 * @param id
 *            Unique identifier for the affiliate
 * @param userId
 *            Reference to the user who is the affiliate
 * @param name
 *            Affiliate's full name
 * @param email
 *            Affiliate's email address
 * @param status
 *            Current status of the affiliate (PENDING, APPROVED, REJECTED,
 *            SUSPENDED)
 * @param code
 *            Unique affiliate code for the affiliate (e.g., "AFFILIATE123")
 * @param commissionRate
 *            Percentage of commission (0-50)
 * @param appliedAt
 *            When the user applied to become a affiliate
 * @param approvedAt
 *            When the affiliate was approved
 * @param rejectedAt
 *            When the affiliate was rejected
 * @param suspendedAt
 *            When the affiliate was suspended
 * @param rejectionReason
 *            Reason for rejection if applicable
 * @param suspensionReason
 *            Reason for suspension if applicable
 * @param bankCode
 *            Bank code (e.g., "001")
 * @param bankAgency
 *            Bank agency number
 * @param bankAccount
 *            Bank account number
 * @param bankAccountType
 *            Type of bank account
 * @param pixKey
 *            Pix key for payments
 * @param createdAt
 *            Record creation timestamp
 * @param updatedAt
 *            Record last update timestamp
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Affiliate {

	private UUID affiliateId;

	public UUID getId() {
		return affiliateId;
	}

	public void setId(UUID id) {
		this.affiliateId = id;
	}
	private UUID userId;
	private String name;
	private String email;
	private AffiliateStatus status;
	private String code;
	private BigDecimal commissionRate;
	private LocalDateTime appliedAt;
	private LocalDateTime approvedAt;
	private LocalDateTime rejectedAt;
	private LocalDateTime suspendedAt;
	private String rejectionReason;
	private String suspensionReason;
	private String bankCode;
	private String bankAgency;
	private String bankAccount;
	private String bankAccountType;
	private String pixKey;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	/**
	 * Checks if the affiliate is currently active and can generate commissions.
	 *
	 * @return true if the affiliate status is APPROVED
	 */
	public boolean isActive() {
		return status == AffiliateStatus.APPROVED;
	}

	/**
	 * Checks if the affiliate can be approved. A affiliate can only be approved if
	 * they are in PENDING status.
	 *
	 * @return true if the affiliate can be approved
	 */
	public boolean canBeApproved() {
		return status == AffiliateStatus.PENDING;
	}

	/**
	 * Checks if the affiliate can be suspended. A affiliate can only be suspended
	 * if they are APPROVED.
	 *
	 * @return true if the affiliate can be suspended
	 */
	public boolean canBeSuspended() {
		return status == AffiliateStatus.APPROVED;
	}

	/**
	 * Checks if the affiliate can be reinstated. A affiliate can only be reinstated
	 * if they are SUSPENDED.
	 *
	 * @return true if the affiliate can be reinstated
	 */
	public boolean canBeReinstated() {
		return status == AffiliateStatus.SUSPENDED;
	}

	/**
	 * Validates if the commission rate is within acceptable bounds.
	 *
	 * @param rate
	 *            The commission rate to validate
	 * @return true if the rate is between 0 and 50 (inclusive)
	 */
	public static boolean isValidCommissionRate(BigDecimal rate) {
		if (rate == null) {
			return false;
		}
		return rate.compareTo(BigDecimal.ZERO) >= 0 && rate.compareTo(new BigDecimal("50")) <= 0;
	}

	/**
	 * Generates a unique code for the affiliate based on their name or UUID.
	 *
	 * @param baseName
	 *            The base name to generate the code from
	 * @return A formatted affiliate code
	 */
	public static String generateCode(String baseName) {
		if (baseName == null || baseName.isBlank()) {
			return "CR" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
		}
		String sanitized = baseName.toUpperCase().replaceAll("[^A-Z0-9]", "");
		String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
		return sanitized.substring(0, Math.min(sanitized.length(), 10)) + suffix;
	}
}
