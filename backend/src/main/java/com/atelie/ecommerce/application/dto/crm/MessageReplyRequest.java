package com.atelie.ecommerce.application.dto.crm;

import jakarta.validation.constraints.NotBlank;



/**
 * DTO para representar a resposta a uma mensagem de contato do cliente.
 */
public record MessageReplyRequest(
    @NotBlank(message = "O conteúdo da resposta não pode estar vazio")
    String reply
) {}
