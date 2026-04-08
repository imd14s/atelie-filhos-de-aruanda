package com.atelie.ecommerce.application.dto.analytics;

/**
 * Registro genérico para métricas demográficas de nome e contagem.
 * Substitui Map<String, Long> para melhor tipagem e swagger.
 */
public record MetricEntry(
    String name,
    Long count
) {}
