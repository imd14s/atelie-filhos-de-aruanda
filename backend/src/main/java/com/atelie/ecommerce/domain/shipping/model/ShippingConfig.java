package com.atelie.ecommerce.domain.shipping.model;

/**
 * Configuração técnica do provedor de frete (ex: API Keys).
 */
public record ShippingConfig(
    String apiKey,
    String apiSecret,
    String baseUrl,
    String token,
    boolean testMode
) {}
