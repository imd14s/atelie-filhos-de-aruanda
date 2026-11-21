package com.atelie.ecommerce.application.dto.promotion;

import java.util.List;
import java.util.UUID;

/**
 * Resposta de uma promoção com suas variantes já ordenadas.
 *
 * @param id
 *            Id interno da promoção (uso do painel).
 * @param name
 *            Nome da promoção e título do carrossel na loja.
 * @param slug
 *            Slug público usado na URL da página da promoção.
 * @param position
 *            Posição do carrossel na Home.
 * @param items
 *            Variantes da promoção na ordem de exibição.
 */
public record PromotionResponse(UUID id, String name, String slug, Integer position, List<PromotionItemResponse> items) {
}
