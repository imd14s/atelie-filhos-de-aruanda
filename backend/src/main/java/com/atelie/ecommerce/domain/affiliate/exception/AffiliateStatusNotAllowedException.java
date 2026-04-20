package com.atelie.ecommerce.domain.affiliate.exception;

public class AffiliateStatusNotAllowedException extends RuntimeException {
    public AffiliateStatusNotAllowedException(String message) {
        super(message);
    }
}