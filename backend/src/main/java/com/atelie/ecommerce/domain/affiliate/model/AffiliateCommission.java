package com.atelie.ecommerce.domain.affiliate.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AffiliateCommission entity representing a commission earned by a Affiliate.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AffiliateCommission {

	private UUID id;
	private UUID affiliateId;
	private UUID orderId;
	private BigDecimal value;
	private CommissionStatus status;
	private LocalDateTime availableAt;
	private LocalDateTime paidAt;
	private LocalDateTime cancelledAt;
	private String cancellationReason;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	/** Default waiting period in days before commission becomes available. */
	public static final int WAITING_PERIOD_DAYS = 7;

	/**
	 * Calculates when the commission becomes available based on creation date.
	 */
	public static LocalDateTime calculateAvailableAt(LocalDateTime createdAt) {
		return createdAt != null ? createdAt.plusDays(WAITING_PERIOD_DAYS) : null;
	}

	/**
	 * Checks if the commission is currently available for payment.
	 */
	public boolean isAvailableForPayment() {
		if (status != CommissionStatus.AVAILABLE) {
			return false;
		}
		return availableAt != null && LocalDateTime.now().isAfter(availableAt);
	}

	/**
	 * Checks if the commission can be released (waiting period passed).
	 */
	public boolean canBeReleased() {
		if (status != CommissionStatus.PENDING) {
			return false;
		}
		LocalDateTime releaseDate = calculateAvailableAt(createdAt);
		return releaseDate != null && LocalDateTime.now().isAfter(releaseDate);
	}

	/**
	 * Checks if the commission can be cancelled.
	 */
	public boolean canBeCancelled() {
		return status == CommissionStatus.PENDING || status == CommissionStatus.AVAILABLE;
	}

	/**
	 * Calculates the commission value based on order total and commission rate.
	 */
	public static BigDecimal calculateCommission(BigDecimal orderSubtotal, BigDecimal commissionRate) {
		if (orderSubtotal == null || commissionRate == null) {
			return BigDecimal.ZERO;
		}
		return orderSubtotal.multiply(commissionRate).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
	}

	/**
	 * Validates if the commission value is positive.
	 */
	public static boolean isValidValue(BigDecimal value) {
		return value != null && value.compareTo(BigDecimal.ZERO) >= 0;
	}
}
