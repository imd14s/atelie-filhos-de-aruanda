package com.atelie.ecommerce.domain.exception;

/**
 * NotFoundException.
 *
 * Use para cenários de recurso não encontrado (ex: categoria inexistente).
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
