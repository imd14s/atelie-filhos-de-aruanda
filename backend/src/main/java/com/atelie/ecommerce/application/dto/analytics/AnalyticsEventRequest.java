package com.atelie.ecommerce.application.dto.analytics;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO para gravar um evento de analytics.
 *
 * @param eventType
 *            tipo do evento (VIEW, CART_ADD, PURCHASE, etc.)
 * @param productId
 *            ID do produto relacionado (opcional)
 * @param userId
 *            ID do usuario relacionado (opcional)
 * @param sessionId
 *            identificador da sessao do visitante
 * @param deviceType
 *            tipo de dispositivo (Desktop, Mobile, Tablet)
 * @param browser
 *            navegador utilizado
 * @param country
 *            pais do visitante
 * @param state
 *            estado do visitante
 * @param city
 *            cidade do visitante
 * @param metadata
 *            metadata adicional do evento
 * @return instancia imutavel da requisicao de evento de analytics
 */
public record AnalyticsEventRequest(@NotBlank String eventType, UUID productId, UUID variantId, UUID userId,
		String sessionId, String deviceType, String browser, String country, String state, String city,
		AnalyticsEventMetadata metadata) {
}
