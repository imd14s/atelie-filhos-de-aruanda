package com.atelie.ecommerce.domain.payment.model;

/**
 * Configuração técnica do provedor de pagamento.
 * Substitui o antigo Map<String, Object> 'config'.
 */
public record PaymentConfig(
    String publicKey,
    String accessToken,
    String webhookSecret,
    boolean sandbox
) {}
