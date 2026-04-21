package com.atelie.ecommerce.application.dto.affiliate;

import java.util.UUID;



/**
 * DTO para solicitação de mensagem de suporte.
 * Utilizado pelo affiliate para enviar mensagem ao admin.
 */
public record AffiliateSupportMessageRequest(
    UUID affiliateId,
    String message
) {}
