package com.atelie.ecommerce.application.dto.promotion;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * Ordem desejada das promoções na Home. Ids repetidos são ignorados e a ordem
 * da lista é preservada.
 *
 * @param promotionIds
 *            Ids das promoções na ordem em que devem aparecer os carrosséis.
 */
public record ReorderPromotionsRequest(
		@NotNull @NotEmpty(message = "Informe ao menos uma promoção") List<UUID> promotionIds) {
}
