package com.atelie.ecommerce.domain.exception;

/**
 * ConflictException.
 *
 * Use para cenários de conflito (ex: e-mail já cadastrado).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
