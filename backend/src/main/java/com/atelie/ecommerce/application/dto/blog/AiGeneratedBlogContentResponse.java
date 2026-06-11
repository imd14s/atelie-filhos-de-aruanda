package com.atelie.ecommerce.application.dto.blog;

/**
 * Saída da geração de conteúdo de blog via IA.
 *
 * @param title   título gerado/otimizado.
 * @param content artigo gerado em HTML (com as imagens originais preservadas).
 */
public record AiGeneratedBlogContentResponse(String title, String content) {
}
