package com.atelie.ecommerce.application.dto.creator;

import java.util.UUID;

/**
 * DTO para solicitação de mensagem de suporte.
 * Utilizado pelo creator para enviar mensagem ao admin.
 */
public record CreatorSupportMessageRequest(
    UUID creatorId,
    String message
) {}
