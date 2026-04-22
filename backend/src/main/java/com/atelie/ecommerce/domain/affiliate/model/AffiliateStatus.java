package com.atelie.ecommerce.domain.affiliate.model;

/**
 * Enum representing the possible statuses of a Affiliate in the affiliate
 * program.
 *
 * <p>
 * Status transitions follow these rules:
 *
 * <ul>
 * <li>PENDING -> APPROVED (Admin approves)
 * <li>PENDING -> REJECTED (Admin rejects)
 * <li>APPROVED -> SUSPENDED (Admin suspends)
 * <li>SUSPENDED -> APPROVED (Admin reinstates)
 * <li>REJECTED -> PENDING (User reapplies - new application)
 * </ul>
 */
public enum AffiliateStatus {

	/**
	 * Initial status when a user applies to become a affiliate. Awaiting admin
	 * approval.
	 */
	PENDING,

	/**
	 * Affiliate has been approved and is active. Can generate coupons and earn
	 * commissions.
	 */
	APPROVED,

	/**
	 * Affiliate application was rejected by admin. Cannot reapply with the same
	 * application.
	 */
	REJECTED,

	/**
	 * Affiliate was suspended by admin. Cannot earn commissions or use their code.
	 * Can potentially be reinstated.
	 */
	SUSPENDED
}
