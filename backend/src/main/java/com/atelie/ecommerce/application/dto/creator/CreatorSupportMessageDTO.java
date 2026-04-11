package com.atelie.ecommerce.application.dto.creator;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO para mensagem de suporte do creator.
 * Utilizado para comunicação entre creator e admin.
 */
public record CreatorSupportMessageDTO(
    UUID id,
    UUID creatorId,
    String message,
    String response,
    String status,
    LocalDateTime createdAt,
    LocalDateTime respondedAt
) {}
