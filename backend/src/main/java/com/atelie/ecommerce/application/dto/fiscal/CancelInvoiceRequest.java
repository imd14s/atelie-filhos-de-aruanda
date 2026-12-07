package com.atelie.ecommerce.application.dto.fiscal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Pedido de cancelamento de NF-e.
 *
 * @param reason justificativa (15 a 255 caracteres)
 */
public record CancelInvoiceRequest(@NotBlank(message = "Informe o motivo do cancelamento")
		@Size(min = 15, max = 255, message = "O motivo deve ter entre 15 e 255 caracteres") String reason) {
}
