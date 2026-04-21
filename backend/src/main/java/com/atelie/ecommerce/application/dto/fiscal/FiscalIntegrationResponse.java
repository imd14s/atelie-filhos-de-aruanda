package com.atelie.ecommerce.application.dto.fiscal;

import java.time.LocalDateTime;
import java.util.UUID;



public record FiscalIntegrationResponse(
        UUID id,
        String providerName,
        String apiUrl,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
