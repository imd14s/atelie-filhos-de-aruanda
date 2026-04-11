package com.atelie.ecommerce.domain.affiliate.exception;

import com.atelie.ecommerce.domain.exception.BusinessException;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;

/**
 * Exception thrown when a affiliate's status is invalid for the requested operation.
 * 
 * <p>This exception is thrown when attempting to perform an operation on a affiliate
 * that is not in the correct status. For example, trying to approve a affiliate
 * that is already APPROVED, or trying to suspend a REJECTED affiliate.</p>
 * 
 * @param currentStatus The current status of the affiliate
 * @param requiredStatus The required status for the operation
 */
public class AffiliateInvalidStatusException extends BusinessException {

    public AffiliateInvalidStatusException(AffiliateStatus currentStatus, String operation) {
        super("Cannot perform operation '" + operation + "' on affiliate with status: " + currentStatus);
    }

    public AffiliateInvalidStatusException(String message) {
        super(message);
    }

    public AffiliateInvalidStatusException(String message, Throwable cause) {
        super(message, cause);
    }
}
