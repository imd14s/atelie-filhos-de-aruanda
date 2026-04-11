package com.atelie.ecommerce.domain.creator.exception;

import com.atelie.ecommerce.domain.exception.BusinessException;

/**
 * Exception thrown when attempting to create a creator that already exists.
 * 
 * <p>A user can only be one creator. If an attempt is made to create
 * a second creator for the same user, this exception is thrown.</p>
 * 
 * @param userId The ID of the user who already has a creator profile
 */
public class CreatorAlreadyExistsException extends BusinessException {

    public CreatorAlreadyExistsException(String userId) {
        super("User already has a creator profile: " + userId);
    }

    public CreatorAlreadyExistsException(String userId, Throwable cause) {
        super("User already has a creator profile: " + userId, cause);
    }
}
