package com.atelie.ecommerce.application.dto.settings;
 
/**
 * Sub-DTO para configurações técnicas do provedor de pagamento.
 */
public record PaymentConfigRequest(
    String publicKey,
    String accessToken,
    String webhookSecret,
    boolean sandbox
) {}
