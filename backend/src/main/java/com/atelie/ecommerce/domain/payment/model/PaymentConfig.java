package com.atelie.ecommerce.domain.payment.model;


import com.fasterxml.jackson.annotation.JsonProperty;
/**
 * Configuração técnica do provedor de pagamento.
 * Substitui o antigo Map<String, Object> 'config'.
 */
public record PaymentConfig(
    @JsonProperty("public_key") String publicKey,
    @JsonProperty("access_token") String accessToken,
    @JsonProperty("webhook_secret") String webhookSecret,
    boolean sandbox
) {}
