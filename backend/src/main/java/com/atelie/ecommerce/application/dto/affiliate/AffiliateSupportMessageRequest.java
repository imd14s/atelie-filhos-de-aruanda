package com.atelie.ecommerce.application.dto.affiliate;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import com.atelie.ecommerce.application.validator.NoMaliciousContent;

/**
 * DTO para solicitação de mensagem de suporte. Utilizado pelo affiliate para
 * enviar mensagem ao admin.
 */
public record AffiliateSupportMessageRequest(
    UUID affiliateId, 
    @NotBlank @Size(max = 2000) @NoMaliciousContent String message
) {
}
