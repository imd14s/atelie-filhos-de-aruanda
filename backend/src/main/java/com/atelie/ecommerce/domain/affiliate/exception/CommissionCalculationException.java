package com.atelie.ecommerce.domain.affiliate.exception;

import java.math.BigDecimal;

import com.atelie.ecommerce.domain.exception.BusinessException;

/**
 * Exception thrown when commission calculation fails.
 * 
 * <p>This exception is thrown when there is an error calculating
 * the commission for a affiliate, such as invalid order data or
 * commission rate.</p>
 * 
 * @param orderId The ID of the order that caused the error
 * @param reason The reason for the calculation failure
 */
public class CommissionCalculationException extends BusinessException {

    public CommissionCalculationException(String orderId, String reason) {
        super("Commission calculation failed for order " + orderId + ": " + reason);
    }

    public CommissionCalculationException(String orderId, String reason, Throwable cause) {
        super("Commission calculation failed for order " + orderId + ": " + reason, cause);
    }

    public CommissionCalculationException(BigDecimal value, String reason) {
        super("Commission calculation failed for value " + value + ": " + reason);
    }
}
