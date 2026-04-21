package com.atelie.ecommerce.api.common.exception;
import java.util.List;




/**
 * Exception thrown when address validation fails.
 * Carries a list of validation error messages.
 */
public class ValidationException extends RuntimeException {

    private final List<String> errors;

    public ValidationException(List<String> errors) {
        this.errors = errors;
    }

    public List<String> getErrors() {
        return errors;
    }
}