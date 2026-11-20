package com.atelie.ecommerce.infrastructure.persistence.promotion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

/**
 * Testes DDT de persistência da substituição de variantes de uma promoção.
 *
 * <p>O cenário crítico é adicionar uma variante mantendo as já escolhidas: o
 * banco possui chave única (promotion_id, variant_id), então os itens antigos
 * precisam ser removidos antes de gravar os novos — caso contrário o insert
 * bate no item ainda existente e a API devolve 409.
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("DDT - Substituição de itens de promoção no banco")
class PromotionItemReplacementRepositoryTest {

	private static final UUID FIRST_VARIANT_ID = UUID.fromString("a1111111-1111-1111-1111-111111111111");
	private static final UUID SECOND_VARIANT_ID = UUID.fromString("a2222222-2222-2222-2222-222222222222");
	private static final UUID THIRD_VARIANT_ID = UUID.fromString("a3333333-3333-3333-3333-333333333333");

	@Autowired
	private TestEntityManager entityManager;

	@Autowired
	private JpaPromotionItemRepository itemRepository;

	@Autowired
	private JpaPromotionRepository promotionRepository;

	record ReplacementScenario(String description, List<UUID> initialVariantIds, List<UUID> requestedVariantIds) {
	}

	static Stream<ReplacementScenario> replacementScenarios() {
		return Stream.of(
				new ReplacementScenario("P01 - Adiciona a segunda variante mantendo a primeira",
						List.of(FIRST_VARIANT_ID), List.of(FIRST_VARIANT_ID, SECOND_VARIANT_ID)),
				new ReplacementScenario("P02 - Troca a variante escolhida",
						List.of(FIRST_VARIANT_ID), List.of(SECOND_VARIANT_ID)),
				new ReplacementScenario("P03 - Adiciona a terceira variante mantendo as duas primeiras",
						List.of(FIRST_VARIANT_ID, SECOND_VARIANT_ID),
						List.of(FIRST_VARIANT_ID, SECOND_VARIANT_ID, THIRD_VARIANT_ID)),
				new ReplacementScenario("P04 - Remove todas as variantes",
						List.of(FIRST_VARIANT_ID), List.of()));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("replacementScenarios")
	@DisplayName("replaceItems - grava a seleção final sem conflito de chave única")
	void replaceItems_ShouldPersistFinalSelection(ReplacementScenario scenario) {
		PromotionEntity promotion = createPromotion();
		createVariants();
		persistItems(promotion.getId(), scenario.initialVariantIds());

		itemRepository.deleteByPromotionId(promotion.getId());
		List<PromotionItemEntity> requestedItems = new ArrayList<>();
		for (int position = 0; position < scenario.requestedVariantIds().size(); position++) {
			requestedItems.add(buildItem(promotion.getId(), scenario.requestedVariantIds().get(position), position));
		}
		itemRepository.saveAll(requestedItems);
		entityManager.flush();

		List<UUID> persistedVariantIds = itemRepository.findByPromotionIdOrderByPositionAsc(promotion.getId())
				.stream().map(PromotionItemEntity::getVariantId).toList();
		assertEquals(scenario.requestedVariantIds(), persistedVariantIds);
	}

	/**
	 * Cria e persiste uma promoção vazia para o cenário.
	 *
	 * @return Promoção persistida.
	 */
	private PromotionEntity createPromotion() {
		PromotionEntity promotion = new PromotionEntity();
		promotion.setName("Promoção de Teste");
		promotion.setSlug("promocao-teste-" + UUID.randomUUID());
		promotion.setPosition(0);
		return entityManager.persistAndFlush(promotion);
	}

	/**
	 * Cria um produto com as três variantes usadas nos cenários.
	 */
	private void createVariants() {
		ProductEntity product = ProductEntity.builder().id(UUID.randomUUID()).title("Produto da Promoção")
				.active(true).variants(new ArrayList<>()).build();
		product.getVariants().add(buildVariant(product, FIRST_VARIANT_ID, "SKU-PROMO-1"));
		product.getVariants().add(buildVariant(product, SECOND_VARIANT_ID, "SKU-PROMO-2"));
		product.getVariants().add(buildVariant(product, THIRD_VARIANT_ID, "SKU-PROMO-3"));
		entityManager.persistAndFlush(product);
	}

	/**
	 * Monta uma variante ativa do produto informado.
	 *
	 * @param product
	 *            Produto pai da variante.
	 * @param variantId
	 *            Id fixo da variante no cenário.
	 * @param sku
	 *            SKU único da variante.
	 * @return Variante pronta para persistência.
	 */
	private ProductVariantEntity buildVariant(ProductEntity product, UUID variantId, String sku) {
		return ProductVariantEntity.builder().id(variantId).product(product).sku(sku).title("Variante " + sku)
				.stock(5).active(true).build();
	}

	/**
	 * Grava os itens iniciais da promoção no banco.
	 *
	 * @param promotionId
	 *            Id da promoção.
	 * @param variantIds
	 *            Variantes já escolhidas antes da substituição.
	 */
	private void persistItems(UUID promotionId, List<UUID> variantIds) {
		List<PromotionItemEntity> items = new ArrayList<>();
		for (int position = 0; position < variantIds.size(); position++) {
			items.add(buildItem(promotionId, variantIds.get(position), position));
		}
		itemRepository.saveAll(items);
		entityManager.flush();
	}

	/**
	 * Monta um item de promoção com id próprio.
	 *
	 * @param promotionId
	 *            Id da promoção dona do item.
	 * @param variantId
	 *            Id da variante escolhida.
	 * @param position
	 *            Posição no carrossel.
	 * @return Item pronto para persistência.
	 */
	private PromotionItemEntity buildItem(UUID promotionId, UUID variantId, int position) {
		PromotionItemEntity item = new PromotionItemEntity();
		item.setId(UUID.randomUUID());
		item.setPromotionId(promotionId);
		item.setVariantId(variantId);
		item.setPosition(position);
		return item;
	}
}
