package com.atelie.ecommerce.domain.affiliate.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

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
public class Affiliate {

	private UUID id;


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

	public Affiliate() {}

	public Affiliate(UUID id, UUID userId, String name, String email, AffiliateStatus status, String code,
			BigDecimal commissionRate, LocalDateTime appliedAt, LocalDateTime approvedAt, LocalDateTime rejectedAt,
			LocalDateTime suspendedAt, String rejectionReason, String suspensionReason, String bankCode,
			String bankAgency, String bankAccount, String bankAccountType, String pixKey,
			LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id; this.userId = userId; this.name = name; this.email = email;
		this.status = status; this.code = code; this.commissionRate = commissionRate;
		this.appliedAt = appliedAt; this.approvedAt = approvedAt; this.rejectedAt = rejectedAt;
		this.suspendedAt = suspendedAt; this.rejectionReason = rejectionReason;
		this.suspensionReason = suspensionReason; this.bankCode = bankCode;
		this.bankAgency = bankAgency; this.bankAccount = bankAccount;
		this.bankAccountType = bankAccountType; this.pixKey = pixKey;
		this.createdAt = createdAt; this.updatedAt = updatedAt;
	}

	public static AffiliateBuilder builder() { return new AffiliateBuilder(); }

	public static class AffiliateBuilder {
		private UUID id;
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

		public AffiliateBuilder id(UUID id) { this.id = id; return this; }
		public AffiliateBuilder userId(UUID userId) { this.userId = userId; return this; }
		public AffiliateBuilder name(String name) { this.name = name; return this; }
		public AffiliateBuilder email(String email) { this.email = email; return this; }
		public AffiliateBuilder status(AffiliateStatus status) { this.status = status; return this; }
		public AffiliateBuilder code(String code) { this.code = code; return this; }
		public AffiliateBuilder commissionRate(BigDecimal commissionRate) { this.commissionRate = commissionRate; return this; }
		public AffiliateBuilder appliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; return this; }
		public AffiliateBuilder approvedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; return this; }
		public AffiliateBuilder rejectedAt(LocalDateTime rejectedAt) { this.rejectedAt = rejectedAt; return this; }
		public AffiliateBuilder suspendedAt(LocalDateTime suspendedAt) { this.suspendedAt = suspendedAt; return this; }
		public AffiliateBuilder rejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; return this; }
		public AffiliateBuilder suspensionReason(String suspensionReason) { this.suspensionReason = suspensionReason; return this; }
		public AffiliateBuilder bankCode(String bankCode) { this.bankCode = bankCode; return this; }
		public AffiliateBuilder bankAgency(String bankAgency) { this.bankAgency = bankAgency; return this; }
		public AffiliateBuilder bankAccount(String bankAccount) { this.bankAccount = bankAccount; return this; }
		public AffiliateBuilder bankAccountType(String bankAccountType) { this.bankAccountType = bankAccountType; return this; }
		public AffiliateBuilder pixKey(String pixKey) { this.pixKey = pixKey; return this; }
		public AffiliateBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
		public AffiliateBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

		public Affiliate build() {
			return new Affiliate(id, userId, name, email, status, code, commissionRate, appliedAt, approvedAt, rejectedAt, suspendedAt, rejectionReason, suspensionReason, bankCode, bankAgency, bankAccount, bankAccountType, pixKey, createdAt, updatedAt);
		}
	}

	public UUID getId() { return id; }
	public void setId(UUID id) { this.id = id; }
	public UUID getUserId() { return userId; }
	public void setUserId(UUID userId) { this.userId = userId; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }
	public AffiliateStatus getStatus() { return status; }
	public void setStatus(AffiliateStatus status) { this.status = status; }
	public String getCode() { return code; }
	public void setCode(String code) { this.code = code; }
	public BigDecimal getCommissionRate() { return commissionRate; }
	public void setCommissionRate(BigDecimal commissionRate) { this.commissionRate = commissionRate; }
	public LocalDateTime getAppliedAt() { return appliedAt; }
	public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
	public LocalDateTime getApprovedAt() { return approvedAt; }
	public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
	public LocalDateTime getRejectedAt() { return rejectedAt; }
	public void setRejectedAt(LocalDateTime rejectedAt) { this.rejectedAt = rejectedAt; }
	public LocalDateTime getSuspendedAt() { return suspendedAt; }
	public void setSuspendedAt(LocalDateTime suspendedAt) { this.suspendedAt = suspendedAt; }
	public String getRejectionReason() { return rejectionReason; }
	public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
	public String getSuspensionReason() { return suspensionReason; }
	public void setSuspensionReason(String suspensionReason) { this.suspensionReason = suspensionReason; }
	public String getBankCode() { return bankCode; }
	public void setBankCode(String bankCode) { this.bankCode = bankCode; }
	public String getBankAgency() { return bankAgency; }
	public void setBankAgency(String bankAgency) { this.bankAgency = bankAgency; }
	public String getBankAccount() { return bankAccount; }
	public void setBankAccount(String bankAccount) { this.bankAccount = bankAccount; }
	public String getBankAccountType() { return bankAccountType; }
	public void setBankAccountType(String bankAccountType) { this.bankAccountType = bankAccountType; }
	public String getPixKey() { return pixKey; }
	public void setPixKey(String pixKey) { this.pixKey = pixKey; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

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

	@Override
	public boolean equals(Object other) {
		if (this == other) return true;
		if (other == null || getClass() != other.getClass()) return false;
		Affiliate affiliate = (Affiliate) other;
		return java.util.Objects.equals(id, affiliate.id) &&
				java.util.Objects.equals(userId, affiliate.userId) &&
				java.util.Objects.equals(name, affiliate.name) &&
				java.util.Objects.equals(email, affiliate.email) &&
				status == affiliate.status &&
				java.util.Objects.equals(code, affiliate.code) &&
				java.util.Objects.equals(commissionRate, affiliate.commissionRate) &&
				java.util.Objects.equals(appliedAt, affiliate.appliedAt) &&
				java.util.Objects.equals(approvedAt, affiliate.approvedAt) &&
				java.util.Objects.equals(rejectedAt, affiliate.rejectedAt) &&
				java.util.Objects.equals(suspendedAt, affiliate.suspendedAt) &&
				java.util.Objects.equals(rejectionReason, affiliate.rejectionReason) &&
				java.util.Objects.equals(suspensionReason, affiliate.suspensionReason) &&
				java.util.Objects.equals(bankCode, affiliate.bankCode) &&
				java.util.Objects.equals(bankAgency, affiliate.bankAgency) &&
				java.util.Objects.equals(bankAccount, affiliate.bankAccount) &&
				java.util.Objects.equals(bankAccountType, affiliate.bankAccountType) &&
				java.util.Objects.equals(pixKey, affiliate.pixKey);
	}

	@Override
	public int hashCode() {
		return java.util.Objects.hash(id, userId, name, email, status, code, commissionRate, appliedAt, approvedAt, rejectedAt, suspendedAt, rejectionReason, suspensionReason, bankCode, bankAgency, bankAccount, bankAccountType, pixKey);
	}

	@Override
	public String toString() {
		return "Affiliate{" +
				"id=" + id +
				", userId=" + userId +
				", name='" + name + '\'' +
				", email='" + email + '\'' +
				", status=" + status +
				", code='" + code + '\'' +
				", commissionRate=" + commissionRate +
				", appliedAt=" + appliedAt +
				", approvedAt=" + approvedAt +
				", rejectedAt=" + rejectedAt +
				", suspendedAt=" + suspendedAt +
				", rejectionReason='" + rejectionReason + '\'' +
				", suspensionReason='" + suspensionReason + '\'' +
				", bankCode='" + bankCode + '\'' +
				", bankAgency='" + bankAgency + '\'' +
				", bankAccount='" + bankAccount + '\'' +
				", bankAccountType='" + bankAccountType + '\'' +
				", pixKey='" + pixKey + '\'' +
				", createdAt=" + createdAt +
				", updatedAt=" + updatedAt +
				'}';
	}
}
