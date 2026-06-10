package com.atelie.ecommerce.application.dto.catalog.product;

/**
 * Saída da geração de conteúdo via IA.
 *
 * @param title       título gerado/otimizado.
 * @param description descrição gerada/melhorada (com as imagens originais preservadas).
 */
public record AiGeneratedContentResponse(String title, String description) {
}
