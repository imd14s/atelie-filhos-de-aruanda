package com.atelie.ecommerce.application.dto.marketing;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;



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
