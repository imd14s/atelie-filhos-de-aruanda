package com.atelie.ecommerce.application.dto.analytics;
 
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
 
/**
 * DTO para recebimento de eventos de analytics do frontend.
 */
public record AnalyticsEventRequest(
        @NotBlank(message = "O tipo de evento é obrigatório")
        String eventType,
        UUID productId,
        UUID userId,
        String sessionId,
        String deviceType,
        String browser,
        String country,
        String state,
        String city,
        AnalyticsEventMetadata metadata
) {}
