package com.atelie.ecommerce.application.dto.catalog;

import com.atelie.ecommerce.application.validator.ValidMediaUrl;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;



/**
 * DTO para representar mídia (apenas imagem) em uma avaliação de produto.
 * Vídeos não são mais permitidos.
 */
public record ReviewMediaRequest(
    @NotBlank(message = "A URL da mídia é obrigatória")
    @Size(max = 500, message = "URL muito longa (máximo 500 caracteres)")
    @ValidMediaUrl
    String url,

    @NotBlank(message = "O tipo da mídia é obrigatório")
    @Pattern(regexp = "^IMAGE$", message = "Apenas imagens são permitidas")
    String type
) {}