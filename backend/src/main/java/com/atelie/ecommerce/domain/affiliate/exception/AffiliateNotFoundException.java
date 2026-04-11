package com.atelie.ecommerce.domain.affiliate.exception;

import com.atelie.ecommerce.domain.exception.NotFoundException;

/**
 * Exception thrown when a affiliate is not found in the system.
 * 
 * <p>This exception is thrown when attempting to retrieve, update, or
 * perform operations on a affiliate that does not exist.</p>
 * 
 * @param affiliateId The ID of the affiliate that was not found
 */
public class AffiliateNotFoundException extends NotFoundException {

    public AffiliateNotFoundException(String affiliateId) {
        super("Affiliate not found with ID: " + affiliateId);
    }
}
