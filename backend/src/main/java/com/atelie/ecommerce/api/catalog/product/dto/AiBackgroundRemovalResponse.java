package com.atelie.ecommerce.api.catalog.product.dto;

/**
 * DTO para resposta de remoção de fundo de imagem via IA.
 */
public record AiBackgroundRemovalResponse(
    String newImageUrl
) {}
