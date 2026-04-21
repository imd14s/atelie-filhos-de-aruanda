package com.atelie.ecommerce.application.dto.settings;

import com.fasterxml.jackson.annotation.JsonProperty;



/**
 * Configuração detalhada do provedor de pagamento.
 * Substitui o Map genérico 'config'.
 */
public record PaymentConfigResponse(
    @JsonProperty("public_key") String publicKey,
    @JsonProperty("access_token") String accessToken,
    @JsonProperty("webhook_secret") String webhookSecret,
    boolean sandbox
) {}
