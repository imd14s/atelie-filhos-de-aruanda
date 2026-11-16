package com.atelie.ecommerce.application.service.catalog.home;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.catalog.home.HomeHighlightResponse;
import com.atelie.ecommerce.application.dto.catalog.product.ProductMediaResponse;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.HomeHighlight;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.HomeHighlightRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;

/**
 * Service responsável pelos destaques da Home (carrossel "Destaques do Ateliê").
 *
 * <p>Regras:
 * <ul>
 * <li>o destaque é aplicado por VARIANTE, nunca pelo produto pai;</li>
 * <li>a ordem dos destaques é a ordem de exibição no carrossel;</li>
 * <li>não existe limite mínimo nem máximo de destaques;</li>
 * <li>variantes inativas não são exibidas na vitrine, mas continuam marcadas no
 * painel administrativo (para o admin não perder a ordem montada).</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class HomeHighlightService {

	private final HomeHighlightRepository highlightRepository;
	private final ProductVariantGateway variantGateway;

	/**
	 * Lista os destaques na ordem de exibição do carrossel.
	 *
	 * @param includeInactive
	 *            Quando {@code true}, mantém também as variantes inativas
	 *            (uso do painel administrativo). Quando {@code false}, variante
	 *            inativa é omitida da resposta (uso da loja).
	 * @return Lista de destaques com os dados da variante e a posição.
	 */
	@Transactional(readOnly = true)
	public List<HomeHighlightResponse> listHighlights(boolean includeInactive) {
		List<HomeHighlight> highlights = highlightRepository.findAllOrdered();
		if (highlights.isEmpty()) {
			return List.of();
		}

		List<UUID> variantIds = highlights.stream().map(HomeHighlight::getVariantId).toList();
		Map<UUID, ProductVariant> variantsById = variantGateway.findAllByIds(variantIds).stream()
				.collect(Collectors.toMap(ProductVariant::getId, Function.identity(), (first, second) -> first));

		List<HomeHighlightResponse> responses = new ArrayList<>();
		for (HomeHighlight highlight : highlights) {
			ProductVariant variant = variantsById.get(highlight.getVariantId());
			if (variant == null) {
				continue;
			}
			if (!includeInactive && !Boolean.TRUE.equals(variant.getActive())) {
				continue;
			}
			responses.add(toResponse(variant, highlight.getPosition()));
		}
		return responses;
	}

	/**
	 * Substitui a lista completa de destaques pela ordem recebida. A operação é
	 * idempotente: enviar a mesma lista duas vezes produz o mesmo resultado.
	 *
	 * @param variantIds
	 *            Ids das variantes destacadas na ordem desejada. Ids repetidos
	 *            são removidos mantendo a primeira ocorrência; lista vazia remove
	 *            todos os destaques.
	 * @return Lista de destaques persistida, na nova ordem.
	 * @throws NotFoundException
	 *             Se alguma variante informada não existir.
	 */
	@Transactional
	public List<HomeHighlightResponse> replaceHighlights(List<UUID> variantIds) {
		List<UUID> uniqueVariantIds = removeDuplicates(variantIds);
		validateVariantsExist(uniqueVariantIds);

		highlightRepository.deleteAll();

		List<HomeHighlight> highlights = new ArrayList<>();
		for (int position = 0; position < uniqueVariantIds.size(); position++) {
			highlights.add(HomeHighlight.create(uniqueVariantIds.get(position), position));
		}
		highlightRepository.saveAll(highlights);

		return listHighlights(true);
	}

	/**
	 * Remove os ids repetidos da lista mantendo a ordem da primeira ocorrência.
	 *
	 * @param variantIds
	 *            Lista original de ids de variantes.
	 * @return Lista sem repeticoes, na ordem original.
	 */
	private List<UUID> removeDuplicates(List<UUID> variantIds) {
		if (variantIds == null || variantIds.isEmpty()) {
			return List.of();
		}
		Set<UUID> uniqueIds = new LinkedHashSet<>();
		for (UUID variantId : variantIds) {
			if (variantId != null) {
				uniqueIds.add(variantId);
			}
		}
		return new ArrayList<>(uniqueIds);
	}

	/**
	 * Valida que todas as variantes informadas existem no catálogo.
	 *
	 * @param variantIds
	 *            Ids das variantes a validar.
	 * @throws NotFoundException
	 *             Se alguma variante não existir.
	 */
	private void validateVariantsExist(List<UUID> variantIds) {
		if (variantIds.isEmpty()) {
			return;
		}
		Set<UUID> foundIds = variantGateway.findAllByIds(variantIds).stream()
				.map(ProductVariant::getId)
				.collect(Collectors.toSet());
		for (UUID variantId : variantIds) {
			if (!foundIds.contains(variantId)) {
				throw new NotFoundException("Variante não encontrada para destaque: " + variantId);
			}
		}
	}

	/**
	 * Converte a variante de domínio na resposta de destaque.
	 *
	 * @param variant
	 *            Variante de domínio.
	 * @param position
	 *            Posição do destaque na ordem de exibição.
	 * @return Resposta com os dados da variante e a posição.
	 */
	private HomeHighlightResponse toResponse(ProductVariant variant, Integer position) {
		List<String> images = variant.getImages() == null ? new ArrayList<>() : new ArrayList<>(variant.getImages());
		List<ProductMediaResponse> media = variant.getMedia() == null ? new ArrayList<>()
				: variant.getMedia().stream().map(this::toMediaResponse).toList();

		return new HomeHighlightResponse(variant.getId(), variant.getProductId(), variant.getTitle(),
				variant.getSlug(), variant.getSku(), variant.getColor(), variant.getSize(), variant.getPrice(),
				variant.getOriginalPrice(), variant.getImageUrl(), images, media, variant.getStock(), variant.getActive(),
				position);
	}

	/**
	 * Converte a mídia de domínio na resposta de mídia.
	 *
	 * @param media
	 *            Mídia de domínio.
	 * @return Resposta de mídia com url, tipo e indicação de capa.
	 */
	private ProductMediaResponse toMediaResponse(ProductMedia media) {
		return ProductMediaResponse.builder()
				.mediaUrl(media.getUrl())
				.type(media.getType())
				.isMain(media.isMain())
				.build();
	}
}
