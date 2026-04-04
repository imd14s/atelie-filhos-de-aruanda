package com.atelie.ecommerce.api.settings.dto;
 
/**
 * Sub-DTO para configurações técnicas do provedor de pagamento.
 */
public record PaymentConfigRequest(
    String publicKey,
    String accessToken,
    String webhookSecret,
    boolean sandbox
) {}
