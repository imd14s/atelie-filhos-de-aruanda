package com.atelie.ecommerce.domain.marketing.model;

/**
 * Metadados globais para recuperação de carrinho abandonado.
 */
public record CartMetadata(
    int maxReminders,
    int coolDownDays,
    String campaignSource
) {}
