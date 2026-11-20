package com.atelie.ecommerce.application.dto.promotion;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.application.dto.catalog.product.ProductMediaResponse;

/**
 * Resposta de uma variante escolhida para uma promoção. Reúne os dados
 * necessários para montar o cartão do carrossel e a página da promoção.
 *
 * @param variantId
 *            Id da variante escolhida.
 * @param productId
 *            Id do produto pai da variante.
 * @param title
 *            Título da variante.
 * @param slug
 *            Slug público da variante.
 * @param sku
 *            SKU da variante.
 * @param color
 *            Cor da variante.
 * @param size
 *            Tamanho da variante.
 * @param price
 *            Preço atual da variante.
 * @param originalPrice
 *            Preço anterior da variante.
 * @param imageUrl
 *            URL da imagem de capa da variante.
 * @param images
 *            URLs das imagens da variante.
 * @param media
 *            Mídia da variante (imagens e vídeos).
 * @param stock
 *            Estoque da variante.
 * @param active
 *            Indica se a variante está ativa.
 * @param position
 *            Posição da variante dentro da promoção.
 */
public record PromotionItemResponse(
		UUID variantId,
		UUID productId,
		String title,
		String slug,
		String sku,
		String color,
		String size,
		BigDecimal price,
		BigDecimal originalPrice,
		String imageUrl,
		List<String> images,
		List<ProductMediaResponse> media,
		Integer stock,
		Boolean active,
		Integer position) {
}
