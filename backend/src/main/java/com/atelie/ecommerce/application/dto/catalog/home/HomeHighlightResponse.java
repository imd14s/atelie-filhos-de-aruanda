package com.atelie.ecommerce.application.dto.catalog.home;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.application.dto.catalog.product.ProductMediaResponse;

/**
 * Resposta de uma variante marcada como destaque da Home. Reune os dados da
 * variante (foto, titulo, cor, tamanho, preco) e a posicao de exibicao no
 * carrossel "Destaques do Ateliê".
 *
 * @param variantId
 *            Id da variante destacada.
 * @param productId
 *            Id do produto pai da variante.
 * @param title
 *            Titulo da variante.
 * @param slug
 *            Slug publico da variante.
 * @param sku
 *            SKU da variante.
 * @param color
 *            Cor da variante.
 * @param size
 *            Tamanho da variante.
 * @param price
 *            Preco atual da variante.
 * @param originalPrice
 *            Preco anterior da variante (para exibicao de desconto).
 * @param imageUrl
 *            URL da imagem de capa da variante.
 * @param images
 *            Lista de URLs de imagem da variante.
 * @param media
 *            Midia da variante (imagens e videos).
 * @param stock
 *            Estoque da variante.
 * @param active
 *            Indica se a variante esta ativa.
 * @param position
 *            Posicao do destaque na ordem de exibicao do carrossel.
 */
public record HomeHighlightResponse(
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
