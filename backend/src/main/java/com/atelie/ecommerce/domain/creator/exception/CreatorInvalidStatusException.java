package com.atelie.ecommerce.domain.creator.exception;

import com.atelie.ecommerce.domain.exception.BusinessException;

import com.atelie.ecommerce.domain.creator.model.CreatorStatus;

/**
 * Exception thrown when a creator's status is invalid for the requested operation.
 * 
 * <p>This exception is thrown when attempting to perform an operation on a creator
 * that is not in the correct status. For example, trying to approve a creator
 * that is already APPROVED, or trying to suspend a REJECTED creator.</p>
 * 
 * @param currentStatus The current status of the creator
 * @param requiredStatus The required status for the operation
 */
public class CreatorInvalidStatusException extends BusinessException {

    public CreatorInvalidStatusException(CreatorStatus currentStatus, String operation) {
        super("Cannot perform operation '" + operation + "' on creator with status: " + currentStatus);
    }

    public CreatorInvalidStatusException(String message) {
        super(message);
    }

    public CreatorInvalidStatusException(String message, Throwable cause) {
        super(message, cause);
    }
}
