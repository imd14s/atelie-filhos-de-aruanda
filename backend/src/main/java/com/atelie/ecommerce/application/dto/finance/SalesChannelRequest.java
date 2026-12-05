package com.atelie.ecommerce.application.dto.finance;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada de um canal de venda e suas taxas.
 *
 * @param name   nome do canal
 * @param active indica se o canal participa das sugestões de preço
 * @param notes  observações livres
 * @param fees   taxas cadastradas no canal
 */
public record SalesChannelRequest(
		@NotBlank(message = "O nome do canal é obrigatório") @Size(max = 120, message = "O nome deve ter até 120 caracteres") String name,
		Boolean active,
		@Size(max = 500, message = "A observação deve ter até 500 caracteres") String notes,
		@Valid List<SalesChannelFeeRequest> fees) {
}
