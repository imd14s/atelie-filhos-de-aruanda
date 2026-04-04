package com.atelie.ecommerce.api.settings.dto;

/**
 * Configuração detalhada do provedor de pagamento.
 * Substitui o Map genérico 'config'.
 */
public record PaymentConfigResponse(
    String publicKey,
    String accessToken,
    String webhookSecret,
    boolean sandbox
) {}
