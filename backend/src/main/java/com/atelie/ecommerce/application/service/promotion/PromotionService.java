package com.atelie.ecommerce.application.service.promotion;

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

import com.atelie.ecommerce.application.dto.catalog.product.ProductMediaResponse;
import com.atelie.ecommerce.application.dto.promotion.CreatePromotionRequest;
import com.atelie.ecommerce.application.dto.promotion.PromotionItemResponse;
import com.atelie.ecommerce.application.dto.promotion.PromotionResponse;
import com.atelie.ecommerce.application.dto.promotion.ReorderPromotionsRequest;
import com.atelie.ecommerce.application.dto.promotion.UpdatePromotionRequest;
import com.atelie.ecommerce.core.util.SlugUtil;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.ProductMedia;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.promotion.model.Promotion;
import com.atelie.ecommerce.domain.promotion.model.PromotionItem;
import com.atelie.ecommerce.domain.promotion.repository.PromotionRepository;

/**
 * Regras de negócio das promoções da Home: criação com nome e slug único,
 * renomeação sem quebrar links, exclusão, ordem dos carrosséis e curadoria das
 * variantes de cada promoção.
 *
 * <p>A vitrine mostra apenas promoções com ao menos uma variante ativa; o
 * painel mantém todas as promoções e itens para que o administrador possa
 * corrigi-los sem perder a ordem montada.
 */
@Service
@RequiredArgsConstructor
public class PromotionService {

	private static final String DEFAULT_SLUG = "promocao";
	private static final int MAX_SLUG_BASE_LENGTH = 120;

	private final PromotionRepository promotionRepository;
	private final ProductVariantGateway variantGateway;

	/**
	 * Lista as promoções na ordem de exibição dos carrosséis.
	 *
	 * @param includeInactive
	 *            Quando {@code true}, mantém promoções vazias e variantes
	 *            inativas (uso do painel). Quando {@code false}, oculta ambas
	 *            (uso da vitrine).
	 * @return Promoções ordenadas, com as variantes de cada uma.
	 */
	@Transactional(readOnly = true)
	public List<PromotionResponse> listPromotions(boolean includeInactive) {
		List<PromotionResponse> responses = new ArrayList<>();
		for (Promotion promotion : promotionRepository.findAllOrdered()) {
			PromotionResponse response = buildResponse(promotion, includeInactive);
			if (!includeInactive && response.items().isEmpty()) {
				continue;
			}
			responses.add(response);
		}
		return responses;
	}

	/**
	 * Busca a página pública de uma promoção pelo slug.
	 *
	 * @param slug
	 *            Slug público da promoção.
	 * @return Promoção com as variantes ativas ordenadas.
	 * @throws NotFoundException
	 *             Se o slug não existir ou a promoção não tiver itens ativos.
	 */
	@Transactional(readOnly = true)
	public PromotionResponse getBySlugForStore(String slug) {
		Promotion promotion = promotionRepository.findBySlug(slug)
				.orElseThrow(() -> new NotFoundException("Promoção não encontrada: " + slug));
		PromotionResponse response = buildResponse(promotion, false);
		if (response.items().isEmpty()) {
			throw new NotFoundException("Promoção sem produtos ativos: " + slug);
		}
		return response;
	}

	/**
	 * Cria uma promoção no fim da lista e gera um slug único a partir do nome.
	 *
	 * @param request
	 *            Nome da promoção informado no painel.
	 * @return Promoção criada, sem variantes selecionadas ainda.
	 */
	@Transactional
	public PromotionResponse create(CreatePromotionRequest request) {
		String name = request.name().trim();
		String slug = generateUniqueSlug(name);
		int position = promotionRepository.findAllOrdered().size();
		Promotion promotion = Promotion.create(name, slug, position);
		promotionRepository.save(promotion);
		return buildResponse(promotion, List.of(), Map.of(), true);
	}

	/**
	 * Renomeia uma promoção preservando o slug e a posição atuais.
	 *
	 * @param promotionId
	 *            Id da promoção a renomear.
	 * @param request
	 *            Novo nome da promoção.
	 * @return Promoção atualizada.
	 * @throws NotFoundException
	 *             Se a promoção não existir.
	 */
	@Transactional
	public PromotionResponse rename(UUID promotionId, UpdatePromotionRequest request) {
		Promotion promotion = findById(promotionId);
		promotion.setName(request.name().trim());
		promotionRepository.save(promotion);
		return buildResponse(promotion, true);
	}

	/**
	 * Exclui uma promoção e fecha as posições das promoções restantes.
	 *
	 * @param promotionId
	 *            Id da promoção a excluir.
	 * @throws NotFoundException
	 *             Se a promoção não existir.
	 */
	@Transactional
	public void delete(UUID promotionId) {
		Promotion promotion = findById(promotionId);
		promotionRepository.delete(promotion);
		List<Promotion> remaining = promotionRepository.findAllOrdered().stream()
				.filter(item -> !item.getId().equals(promotionId)).toList();
		renumberPromotions(remaining);
	}

	/**
	 * Aplica uma nova ordem às promoções. Ids repetidos são ignorados, ids
	 * desconhecidos abortam a operação e promoções não informadas são mantidas
	 * no fim da lista.
	 *
	 * @param request
	 *            Ids das promoções na ordem desejada.
	 * @return Promoções reordenadas.
	 * @throws NotFoundException
	 *             Se algum id informado não existir.
	 */
	@Transactional
	public List<PromotionResponse> reorder(ReorderPromotionsRequest request) {
		List<Promotion> allPromotions = promotionRepository.findAllOrdered();
		Map<UUID, Promotion> byId = allPromotions.stream()
				.collect(Collectors.toMap(Promotion::getId, Function.identity(), (first, second) -> first));
		Set<UUID> requestedIds = new LinkedHashSet<>();
		for (UUID promotionId : request.promotionIds()) {
			if (promotionId == null || !byId.containsKey(promotionId)) {
				throw new NotFoundException("Promoção não encontrada: " + promotionId);
			}
			requestedIds.add(promotionId);
		}
		for (Promotion promotion : allPromotions) {
			requestedIds.add(promotion.getId());
		}
		List<Promotion> ordered = new ArrayList<>();
		for (UUID promotionId : requestedIds) {
			Promotion promotion = byId.get(promotionId);
			promotion.setPosition(ordered.size());
			ordered.add(promotion);
		}
		promotionRepository.saveAll(ordered);
		return ordered.stream().map(promotion -> buildResponse(promotion, true)).toList();
	}

	/**
	 * Substitui as variantes de uma promoção pela lista informada. Variantes
	 * repetidas são removidas e qualquer id inexistente aborta a operação antes
	 * de apagar a seleção anterior.
	 *
	 * @param promotionId
	 *            Id da promoção a editar.
	 * @param variantIds
	 *            Ids das variantes na ordem desejada do carrossel.
	 * @return Promoção com a nova seleção de variantes.
	 * @throws NotFoundException
	 *             Se a promoção ou alguma variante não existir.
	 */
	@Transactional
	public PromotionResponse replaceItems(UUID promotionId, List<UUID> variantIds) {
		Promotion promotion = findById(promotionId);
		List<UUID> uniqueVariantIds = removeDuplicates(variantIds);
		Map<UUID, ProductVariant> variantsById = validateVariantsExist(uniqueVariantIds);

		promotionRepository.deleteItemsByPromotionId(promotionId);
		List<PromotionItem> items = new ArrayList<>();
		for (int position = 0; position < uniqueVariantIds.size(); position++) {
			items.add(PromotionItem.create(promotionId, uniqueVariantIds.get(position), position));
		}
		promotionRepository.saveItems(items);

		return buildResponse(promotion, items, variantsById, true);
	}

	/**
	 * Busca uma promoção pelo id ou falha com 404.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 * @return Promoção encontrada.
	 */
	private Promotion findById(UUID promotionId) {
		return promotionRepository.findById(promotionId)
				.orElseThrow(() -> new NotFoundException("Promoção não encontrada: " + promotionId));
	}

	/**
	 * Gera um slug único a partir do nome, acrescentando sufixo numérico quando
	 * outro registro já usa o slug desejado.
	 *
	 * @param name
	 *            Nome da promoção.
	 * @return Slug ainda não usado no catálogo de promoções.
	 */
	private String generateUniqueSlug(String name) {
		String base = SlugUtil.slugify(name);
		if (base.isEmpty()) {
			base = DEFAULT_SLUG;
		}
		if (base.length() > MAX_SLUG_BASE_LENGTH) {
			base = base.substring(0, MAX_SLUG_BASE_LENGTH);
		}
		String candidate = base;
		int suffix = 2;
		while (promotionRepository.findBySlug(candidate).isPresent()) {
			candidate = base + "-" + suffix;
			suffix++;
		}
		return candidate;
	}

	/**
	 * Remove ids repetidos e nulos mantendo a ordem da primeira ocorrência.
	 *
	 * @param variantIds
	 *            Lista original de ids de variantes.
	 * @return Lista sem repetições, na ordem original.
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
	 * Valida a existência das variantes e as carrega em uma única consulta.
	 *
	 * @param variantIds
	 *            Ids das variantes a validar.
	 * @return Mapa das variantes encontradas por id.
	 * @throws NotFoundException
	 *             Se alguma variante não existir.
	 */
	private Map<UUID, ProductVariant> validateVariantsExist(List<UUID> variantIds) {
		if (variantIds.isEmpty()) {
			return Map.of();
		}
		Map<UUID, ProductVariant> variantsById = variantGateway.findAllByIds(variantIds).stream()
				.collect(Collectors.toMap(ProductVariant::getId, Function.identity(), (first, second) -> first));
		for (UUID variantId : variantIds) {
			if (!variantsById.containsKey(variantId)) {
				throw new NotFoundException("Variante não encontrada para promoção: " + variantId);
			}
		}
		return variantsById;
	}

	/**
	 * Reescreve as posições das promoções restantes após uma exclusão.
	 *
	 * @param promotions
	 *            Promoções restantes na ordem desejada.
	 */
	private void renumberPromotions(List<Promotion> promotions) {
		for (int position = 0; position < promotions.size(); position++) {
			promotions.get(position).setPosition(position);
		}
		if (!promotions.isEmpty()) {
			promotionRepository.saveAll(promotions);
		}
	}

	/**
	 * Monta a resposta de uma promoção carregando seus itens do repositório.
	 *
	 * @param promotion
	 *            Promoção persistida.
	 * @param includeInactive
	 *            Indica se variantes inativas devem ser mantidas.
	 * @return Promoção com os itens visíveis segundo o filtro informado.
	 */
	private PromotionResponse buildResponse(Promotion promotion, boolean includeInactive) {
		return buildResponse(promotion, promotionRepository.findItemsByPromotionId(promotion.getId()), null,
				includeInactive);
	}

	/**
	 * Monta a resposta de uma promoção a partir dos itens informados.
	 *
	 * @param promotion
	 *            Promoção persistida.
	 * @param items
	 *            Itens da promoção na ordem do carrossel.
	 * @param knownVariants
	 *            Variantes já carregadas (podem ser nulas).
	 * @param includeInactive
	 *            Indica se variantes inativas devem ser mantidas.
	 * @return Promoção com os itens visíveis segundo o filtro informado.
	 */
	private PromotionResponse buildResponse(Promotion promotion, List<PromotionItem> items,
			Map<UUID, ProductVariant> knownVariants, boolean includeInactive) {
		List<PromotionItemResponse> responses = new ArrayList<>();
		if (!items.isEmpty()) {
			Map<UUID, ProductVariant> variantsById = knownVariants == null
					? loadVariants(items)
					: knownVariants;
			for (PromotionItem item : items) {
				ProductVariant variant = variantsById.get(item.getVariantId());
				if (variant == null) {
					continue;
				}
				if (!includeInactive && !Boolean.TRUE.equals(variant.getActive())) {
					continue;
				}
				responses.add(toItemResponse(variant, item.getPosition()));
			}
		}
		return new PromotionResponse(promotion.getId(), promotion.getName(), promotion.getSlug(),
				promotion.getPosition(), responses);
	}

	/**
	 * Carrega em lote as variantes referenciadas pelos itens de uma promoção.
	 *
	 * @param items
	 *            Itens da promoção.
	 * @return Mapa das variantes encontradas por id.
	 */
	private Map<UUID, ProductVariant> loadVariants(List<PromotionItem> items) {
		List<UUID> variantIds = items.stream().map(PromotionItem::getVariantId).distinct().toList();
		if (variantIds.isEmpty()) {
			return Map.of();
		}
		return variantGateway.findAllByIds(variantIds).stream()
				.collect(Collectors.toMap(ProductVariant::getId, Function.identity(), (first, second) -> first));
	}

	/**
	 * Converte a variante de domínio na resposta de item da promoção.
	 *
	 * @param variant
	 *            Variante de domínio.
	 * @param position
	 *            Posição da variante no carrossel.
	 * @return Resposta com os dados da variante.
	 */
	private PromotionItemResponse toItemResponse(ProductVariant variant, Integer position) {
		List<String> images = variant.getImages() == null ? new ArrayList<>() : new ArrayList<>(variant.getImages());
		List<ProductMediaResponse> media = new ArrayList<>();
		if (variant.getMedia() != null) {
			for (ProductMedia mediaItem : variant.getMedia()) {
				media.add(ProductMediaResponse.builder().mediaUrl(mediaItem.getUrl()).type(mediaItem.getType())
						.isMain(mediaItem.isMain()).build());
			}
		}
		return new PromotionItemResponse(variant.getId(), variant.getProductId(), variant.getTitle(), variant.getSlug(),
				variant.getSku(), variant.getColor(), variant.getSize(), variant.getPrice(), variant.getOriginalPrice(),
				variant.getImageUrl(), images, media, variant.getStock(), variant.getActive(), position);
	}
}
