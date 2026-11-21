package com.atelie.ecommerce.application.dto.promotion;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

/**
 * Nova seleção de variantes de uma promoção. A ordem do array é a ordem de
 * exibição no carrossel; uma lista vazia remove todos os itens.
 *
 * @param variantIds
 *            Ids das variantes na ordem desejada.
 */
public record ReplacePromotionItemsRequest(@NotNull(message = "Informe a lista de variantes") List<UUID> variantIds) {
}
