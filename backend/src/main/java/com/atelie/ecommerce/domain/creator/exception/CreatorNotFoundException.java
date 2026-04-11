package com.atelie.ecommerce.domain.creator.exception;

import com.atelie.ecommerce.domain.exception.NotFoundException;

/**
 * Exception thrown when a creator is not found in the system.
 * 
 * <p>This exception is thrown when attempting to retrieve, update, or
 * perform operations on a creator that does not exist.</p>
 * 
 * @param creatorId The ID of the creator that was not found
 */
public class CreatorNotFoundException extends NotFoundException {

    public CreatorNotFoundException(String creatorId) {
        super("Creator not found with ID: " + creatorId);
    }
}
