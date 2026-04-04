package com.atelie.ecommerce.domain.exception;

/**
 * UnauthorizedException.
 *
 * Use para cenários de autenticação/autorização inválida.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
