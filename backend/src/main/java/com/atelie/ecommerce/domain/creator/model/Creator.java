package com.atelie.ecommerce.domain.creator.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Creator entity representing a content creator in the affiliate program.
 *
 * <p>A Creator is a user who can generate unique discount coupons and earn commissions
 * on sales made through their affiliate code.</p>
 *
 * <p>Business Rules:</p>
 * <ul>
 * <li>Each user can only be one creator</li>
 * <li>Commission rate must be between 0% and 50%</li>
 * <li>Creator code must be unique across the system</li>
 * <li>Status transitions follow a specific state machine</li>
 * </ul>
 *
 * @param id Unique identifier for the creator
 * @param userId Reference to the user who is the creator
 * @param name Creator's full name
 * @param email Creator's email address
 * @param status Current status of the creator (PENDING, APPROVED, REJECTED, SUSPENDED)
 * @param code Unique affiliate code for the creator (e.g., "CREATOR123")
 * @param commissionRate Percentage of commission (0-50)
 * @param appliedAt When the user applied to become a creator
 * @param approvedAt When the creator was approved
 * @param rejectedAt When the creator was rejected
 * @param suspendedAt When the creator was suspended
 * @param rejectionReason Reason for rejection if applicable
 * @param suspensionReason Reason for suspension if applicable
 * @param createdAt Record creation timestamp
 * @param updatedAt Record last update timestamp
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Creator {

    private UUID id;
    private UUID userId;
    private String name;
    private String email;
    private CreatorStatus status;
    private String code;
    private BigDecimal commissionRate;
    private LocalDateTime appliedAt;
    private LocalDateTime approvedAt;
    private LocalDateTime rejectedAt;
    private LocalDateTime suspendedAt;
    private String rejectionReason;
    private String suspensionReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Checks if the creator is currently active and can generate commissions.
     * 
     * @return true if the creator status is APPROVED
     */
    public boolean isActive() {
        return status == CreatorStatus.APPROVED;
    }

    /**
     * Checks if the creator can be approved.
     * A creator can only be approved if they are in PENDING status.
     * 
     * @return true if the creator can be approved
     */
    public boolean canBeApproved() {
        return status == CreatorStatus.PENDING;
    }

    /**
     * Checks if the creator can be suspended.
     * A creator can only be suspended if they are APPROVED.
     * 
     * @return true if the creator can be suspended
     */
    public boolean canBeSuspended() {
        return status == CreatorStatus.APPROVED;
    }

    /**
     * Checks if the creator can be reinstated.
     * A creator can only be reinstated if they are SUSPENDED.
     * 
     * @return true if the creator can be reinstated
     */
    public boolean canBeReinstated() {
        return status == CreatorStatus.SUSPENDED;
    }

    /**
     * Validates if the commission rate is within acceptable bounds.
     * 
     * @param rate The commission rate to validate
     * @return true if the rate is between 0 and 50 (inclusive)
     */
    public static boolean isValidCommissionRate(BigDecimal rate) {
        if (rate == null) {
            return false;
        }
        return rate.compareTo(BigDecimal.ZERO) >= 0 
            && rate.compareTo(new BigDecimal("50")) <= 0;
    }

    /**
     * Generates a unique code for the creator based on their name or UUID.
     * 
     * @param baseName The base name to generate the code from
     * @return A formatted creator code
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
