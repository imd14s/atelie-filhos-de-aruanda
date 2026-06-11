package com.atelie.ecommerce.application.dto.blog;

/**
 * Saída da geração de capa de blog via IA: a URL pública da imagem já armazenada.
 *
 * @param imageUrl URL pública da capa gerada (pronta para usar como coverImageUrl).
 */
public record AiGeneratedBlogCoverResponse(String imageUrl) {
}
