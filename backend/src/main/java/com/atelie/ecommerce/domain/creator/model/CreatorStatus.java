package com.atelie.ecommerce.domain.creator.model;

/**
 * Enum representing the possible statuses of a Creator in the affiliate program.
 * 
 * <p>Status transitions follow these rules:</p>
 * <ul>
 *   <li>PENDING -> APPROVED (Admin approves)</li>
 *   <li>PENDING -> REJECTED (Admin rejects)</li>
 *   <li>APPROVED -> SUSPENDED (Admin suspends)</li>
 *   <li>SUSPENDED -> APPROVED (Admin reinstates)</li>
 *   <li>REJECTED -> PENDING (User reapplies - new application)</li>
 * </ul>
 */
public enum CreatorStatus {

    /**
     * Initial status when a user applies to become a creator.
     * Awaiting admin approval.
     */
    PENDING,

    /**
     * Creator has been approved and is active.
     * Can generate coupons and earn commissions.
     */
    APPROVED,

    /**
     * Creator application was rejected by admin.
     * Cannot reapply with the same application.
     */
    REJECTED,

    /**
     * Creator was suspended by admin.
     * Cannot earn commissions or use their code.
     * Can potentially be reinstated.
     */
    SUSPENDED
}
