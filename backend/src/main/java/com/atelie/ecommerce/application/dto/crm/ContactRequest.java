package com.atelie.ecommerce.application.dto.crm;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;



/**
 * DTO para recebimento de formulários de contato (CP-6.3).
 * Implementado como Record para imutabilidade e clareza.
 * Inclui validações estritas para garantir a integridade dos dados CRM.
 */
public record ContactRequest(
    @NotBlank(message = "O nome é obrigatório")
    @Size(min = 2, max = 100, message = "O nome deve ter entre 2 e 100 caracteres")
    String name,

    @NotBlank(message = "O e-mail é obrigatório")
    @Email(message = "E-mail inválido")
    String email,

    @NotBlank(message = "O assunto é obrigatório")
    @Size(min = 5, max = 150, message = "O assunto deve ter entre 5 e 150 caracteres")
    String subject,

    @NotBlank(message = "A mensagem é obrigatória")
    @Size(min = 10, max = 2000, message = "A mensagem deve ter entre 10 e 2000 caracteres")
    String message
) {}
