package com.atelie.ecommerce.application.dto.admin;

import jakarta.validation.constraints.NotBlank;



/**
 * DTO para representar a resposta do administrador a uma avaliação de produto.
 */
public record ReviewReplyRequest(
    @NotBlank(message = "O conteúdo da resposta não pode estar vazio")
    String reply
) {}
