package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;



public record ProductQuestionResponse(
        UUID id,
        UUID productId,
        UUID userId,
        String userName, // Ou userFirstName, não expor senha/email se não necessário
        String question,
        String answer,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
