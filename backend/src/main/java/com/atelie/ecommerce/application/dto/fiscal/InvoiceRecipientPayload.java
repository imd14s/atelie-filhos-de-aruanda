package com.atelie.ecommerce.application.dto.fiscal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

/**
 * Destinatário da nota.
 *
 * @param name     nome ou razão social
 * @param document CPF ou CNPJ
 * @param email    e-mail
 * @param phone    telefone
 * @param address  endereço
 */
public record InvoiceRecipientPayload(@Size(max = 60, message = "Nome com no máximo 60 caracteres") String name,
		@Size(max = 20, message = "CPF/CNPJ inválido") String document,
		@Size(max = 60, message = "E-mail com no máximo 60 caracteres") String email,
		@Size(max = 20, message = "Telefone inválido") String phone, @Valid FiscalAddressPayload address) {
}
