package com.atelie.ecommerce.application.dto.catalog.product;

/**
 * DTO para resposta de remoção de fundo de imagem via IA.
 */
public record AiBackgroundRemovalResponse(
    String newImageUrl
) {}
