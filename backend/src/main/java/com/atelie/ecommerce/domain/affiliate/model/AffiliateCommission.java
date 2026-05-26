package com.atelie.ecommerce.domain.affiliate.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * AffiliateCommission entity representing a commission earned by a Affiliate.
 */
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

	public AffiliateCommission() {}

	public AffiliateCommission(UUID id, UUID affiliateId, UUID orderId, BigDecimal value,
			CommissionStatus status, LocalDateTime availableAt, LocalDateTime paidAt,
			LocalDateTime cancelledAt, String cancellationReason,
			LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id; this.affiliateId = affiliateId; this.orderId = orderId;
		this.value = value; this.status = status; this.availableAt = availableAt;
		this.paidAt = paidAt; this.cancelledAt = cancelledAt;
		this.cancellationReason = cancellationReason;
		this.createdAt = createdAt; this.updatedAt = updatedAt;
	}

	public static AffiliateCommissionBuilder builder() { return new AffiliateCommissionBuilder(); }

	public static class AffiliateCommissionBuilder {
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

		public AffiliateCommissionBuilder id(UUID id) { this.id = id; return this; }
		public AffiliateCommissionBuilder affiliateId(UUID affiliateId) { this.affiliateId = affiliateId; return this; }
		public AffiliateCommissionBuilder orderId(UUID orderId) { this.orderId = orderId; return this; }
		public AffiliateCommissionBuilder value(BigDecimal value) { this.value = value; return this; }
		public AffiliateCommissionBuilder status(CommissionStatus status) { this.status = status; return this; }
		public AffiliateCommissionBuilder availableAt(LocalDateTime availableAt) { this.availableAt = availableAt; return this; }
		public AffiliateCommissionBuilder paidAt(LocalDateTime paidAt) { this.paidAt = paidAt; return this; }
		public AffiliateCommissionBuilder cancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; return this; }
		public AffiliateCommissionBuilder cancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; return this; }
		public AffiliateCommissionBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
		public AffiliateCommissionBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

		public AffiliateCommission build() {
			return new AffiliateCommission(id, affiliateId, orderId, value, status, availableAt, paidAt, cancelledAt, cancellationReason, createdAt, updatedAt);
		}
	}

	public UUID getId() { return id; }
	public void setId(UUID id) { this.id = id; }
	public UUID getAffiliateId() { return affiliateId; }
	public void setAffiliateId(UUID affiliateId) { this.affiliateId = affiliateId; }
	public UUID getOrderId() { return orderId; }
	public void setOrderId(UUID orderId) { this.orderId = orderId; }
	public BigDecimal getValue() { return value; }
	public void setValue(BigDecimal value) { this.value = value; }
	public CommissionStatus getStatus() { return status; }
	public void setStatus(CommissionStatus status) { this.status = status; }
	public LocalDateTime getAvailableAt() { return availableAt; }
	public void setAvailableAt(LocalDateTime availableAt) { this.availableAt = availableAt; }
	public LocalDateTime getPaidAt() { return paidAt; }
	public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
	public LocalDateTime getCancelledAt() { return cancelledAt; }
	public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }
	public String getCancellationReason() { return cancellationReason; }
	public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
	public LocalDateTime getCreatedAt() { return createdAt; }
	public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
	public LocalDateTime getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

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
     * Marks the commission as paid. Only AVAILABLE commissions can be paid.
     * Sets status to PAID and paidAt to current timestamp.
     * @throws IllegalStateException if commission is not in AVAILABLE status
     */
    public void markAsPaid() {
        if (status != CommissionStatus.AVAILABLE) {
            throw new IllegalStateException(
                "Commission cannot be paid in its current status: " + status);
        }
        this.status = CommissionStatus.PAID;
        this.paidAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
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

	@Override
	public boolean equals(Object otherObject) {
		if (this == otherObject) return true;
		if (otherObject == null || getClass() != otherObject.getClass()) return false;
		AffiliateCommission that = (AffiliateCommission) otherObject;
		return Objects.equals(id, that.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id);
	}

	@Override
	public String toString() {
		return "AffiliateCommission{id=" + id + ", affiliateId=" + affiliateId + ", orderId=" + orderId
				+ ", value=" + value + ", status=" + status + "}";
	}
}
