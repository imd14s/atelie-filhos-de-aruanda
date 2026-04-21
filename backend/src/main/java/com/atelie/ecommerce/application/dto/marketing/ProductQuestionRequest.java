package com.atelie.ecommerce.application.dto.marketing;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;



/**
 * DTO para solicitação de nova pergunta sobre um produto.
 */
public record ProductQuestionRequest(
    @NotNull(message = "O ID do produto é obrigatório.")
    UUID productId,
    
    @NotBlank(message = "A pergunta não pode estar vazia.")
    String question
) {
}
