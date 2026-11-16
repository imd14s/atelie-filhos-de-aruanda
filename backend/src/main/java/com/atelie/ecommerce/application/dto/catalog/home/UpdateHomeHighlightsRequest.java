package com.atelie.ecommerce.application.dto.catalog.home;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

/**
 * Requisição de atualização da lista completa de destaques da Home. A ordem dos
 * ids enviados é exatamente a ordem de exibição no carrossel da loja.
 *
 * @param variantIds
 *            Ids das variantes destacadas, na ordem desejada. Lista vazia remove
 *            todos os destaques.
 */
public record UpdateHomeHighlightsRequest(
		@NotNull(message = "A lista de destaques não pode ser nula")
		List<UUID> variantIds) {
}
