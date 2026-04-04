package com.atelie.ecommerce.domain.marketing.model;

/**
 * Gatilho para recuperação de carrinho abandonado.
 */
public record CartTrigger(
    int delayInMinutes,
    String templateId,
    boolean active
) {}
