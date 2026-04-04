package com.atelie.ecommerce.domain.shipping.model;

/**
 * Cabeçalhos customizados para API de frete (ex: User-Agent, Auth).
 */
public record ShippingHeaders(
    String userAgent,
    String contentType,
    String authorization,
    String applicationToken
) {}
