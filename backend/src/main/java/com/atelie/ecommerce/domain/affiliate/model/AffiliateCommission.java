package com.atelie.ecommerce.domain.affiliate.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

/**
* AffiliateCommission entity representing a commission earned by a Affiliate.
* 
* <p>Commissions are earned when a customer makes a purchase using a affiliate's
* unique affiliate code. The commission goes through several statuses before
* being paid to the affiliate.</p>
* 
* <p>Business Rules:</p>
* <ul>
*   <li>Commission is calculated only on product value (excluding shipping)</li>
*   <li>Commission must wait 7 days before becoming AVAILABLE (waiting period)</li>
*   <li>Commission can be CANCELLED if the order is refunded/cancelled</li>
*   <li>Affiliate must be APPROVED to earn commissions</li>
* </ul>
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

    /**
     * Default waiting period in days before commission becomes available.
     */
    public static final int WAITING_PERIOD_DAYS = 7;

    /**
     * Calculates when the commission becomes available based on creation date.
     * 
     * @param createdAt The creation timestamp
     * @return The timestamp when the commission becomes available
     */
    public static LocalDateTime calculateAvailableAt(LocalDateTime createdAt) {
        return createdAt != null ? createdAt.plusDays(WAITING_PERIOD_DAYS) : null;
    }

    /**
     * Checks if the commission is currently available for payment.
     * 
     * @return true if status is AVAILABLE and current time is past availableAt
     */
    public boolean isAvailableForPayment() {
        if (status != CommissionStatus.AVAILABLE) {
            return false;
        }
        return availableAt != null && LocalDateTime.now().isAfter(availableAt);
    }

    /**
     * Checks if the commission can be released (waiting period passed).
     * 
     * @return true if the commission can transition from PENDING to AVAILABLE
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
     * A commission can be cancelled if it's PENDING or AVAILABLE.
     * 
     * @return true if the commission can be cancelled
     */
    public boolean canBeCancelled() {
        return status == CommissionStatus.PENDING || status == CommissionStatus.AVAILABLE;
    }

    /**
     * Calculates the commission value based on order total and commission rate.
     * Commission is calculated only on product value, excluding shipping.
     * 
     * @param orderSubtotal The subtotal of the order (products only)
     * @param commissionRate The affiliate's commission rate percentage
     * @return The calculated commission value
     */
    public static BigDecimal calculateCommission(BigDecimal orderSubtotal, BigDecimal commissionRate) {
        if (orderSubtotal == null || commissionRate == null) {
            return BigDecimal.ZERO;
        }
        return orderSubtotal.multiply(commissionRate)
            .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    /**
     * Validates if the commission value is positive.
     * 
     * @param value The commission value to validate
     * @return true if the value is greater than or equal to zero
     */
    public static boolean isValidValue(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) >= 0;
    }
}
