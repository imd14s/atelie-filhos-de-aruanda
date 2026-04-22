package com.atelie.ecommerce.application.dto.analytics;

import java.math.BigDecimal;

/**
 * Metadata associada a um evento de analytics.
 *
 * @param pagePath
 *            caminho da pagina visitada
 * @param referrer
 *            URL de origem do visitante
 * @param label
 *            rotulo descritivo do evento
 * @param value
 *            valor numerico associado ao evento
 * @param category
 *            categoria do evento
 * @return instancia imutavel de metadata de evento
 */
public record AnalyticsEventMetadata(String pagePath, String referrer, String label, BigDecimal value,
		String category) {
}
