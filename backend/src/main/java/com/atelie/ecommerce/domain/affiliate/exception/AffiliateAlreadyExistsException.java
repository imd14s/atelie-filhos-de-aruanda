package com.atelie.ecommerce.domain.affiliate.exception;

import com.atelie.ecommerce.domain.exception.BusinessException;

/**
 * Exception thrown when attempting to create a affiliate that already exists.
 * 
 * <p>A user can only be one affiliate. If an attempt is made to create
 * a second affiliate for the same user, this exception is thrown.</p>
 * 
 * @param userId The ID of the user who already has a affiliate profile
 */
public class AffiliateAlreadyExistsException extends BusinessException {

    public AffiliateAlreadyExistsException(String userId) {
        super("User already has a affiliate profile: " + userId);
    }

    public AffiliateAlreadyExistsException(String userId, Throwable cause) {
        super("User already has a affiliate profile: " + userId, cause);
    }
}
