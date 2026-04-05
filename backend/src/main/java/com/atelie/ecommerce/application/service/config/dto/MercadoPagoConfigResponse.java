package com.atelie.ecommerce.application.service.config.dto;

public record MercadoPagoConfigResponse(
        boolean disabled,
        String publicKey
) {
}
