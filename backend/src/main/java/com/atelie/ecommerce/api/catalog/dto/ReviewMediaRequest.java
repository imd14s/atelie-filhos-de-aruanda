package com.atelie.ecommerce.api.catalog.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO para representar mídia (imagem/vídeo) em uma avaliação de produto.
 */
public record ReviewMediaRequest(
    @NotBlank(message = "A URL da mídia é obrigatória")
    String url,
    
    @NotBlank(message = "O tipo da mídia é obrigatório (IMAGE/VIDEO)")
    String type
) {}
