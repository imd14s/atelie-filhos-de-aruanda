package com.atelie.ecommerce.application.service.promotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.dto.promotion.CreatePromotionRequest;
import com.atelie.ecommerce.application.dto.promotion.PromotionResponse;
import com.atelie.ecommerce.application.dto.promotion.ReorderPromotionsRequest;
import com.atelie.ecommerce.application.dto.promotion.UpdatePromotionRequest;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.promotion.model.Promotion;
import com.atelie.ecommerce.domain.promotion.model.PromotionItem;
import com.atelie.ecommerce.domain.promotion.repository.PromotionRepository;

/**
 * Testes DDT do {@link PromotionService}: visibilidade na vitrine, ordem dos
 * carrosséis, slug único, renomeação, exclusão, reordenação e substituição dos
 * produtos de uma promoção (incluindo o 404 atômico).
 */
@ExtendWith(MockitoExtension.class)
class PromotionServiceDDTTest {

	private static final UUID FIRST_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
	private static final UUID SECOND_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
	private static final UUID UNKNOWN_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");

	@Mock
	private PromotionRepository promotionRepository;

	@Mock
	private ProductVariantGateway variantGateway;

	@InjectMocks
	private PromotionService promotionService;

	record VisibilityScenario(String description, boolean includeInactive, boolean variantActive, int expectedPromotions,
			int expectedItems) {
	}

	static Stream<VisibilityScenario> listScenarios() {
		return Stream.of(
				new VisibilityScenario("P01 - Vitrine sem promoções retorna lista vazia", false, true, 0, 0),
				new VisibilityScenario("P02 - Promoção com variante ativa aparece na vitrine", false, true, 1, 1),
				new VisibilityScenario("P03 - Variante inativa é ocultada na vitrine", false, false, 0, 0),
				new VisibilityScenario("P04 - Variante inativa permanece no painel", true, false, 1, 1));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("listScenarios")
	@DisplayName("listPromotions() - aplica as regras de visibilidade da vitrine e do painel")
	void listPromotions_ShouldApplyVisibilityRules(VisibilityScenario scenario) {
		Promotion promotion = buildPromotion("Promoção de Velas", "promocao-de-velas", 0);
		UUID variantId = UUID.randomUUID();
		when(promotionRepository.findAllOrdered())
				.thenReturn(scenario.expectedPromotions() == 0 && !scenario.includeInactive() ? List.of() : List.of(promotion));
		lenient().when(promotionRepository.findItemsByPromotionId(promotion.getId()))
				.thenReturn(List.of(buildItem(promotion.getId(), variantId, 0)));
		lenient().when(variantGateway.findAllByIds(anyList()))
				.thenReturn(List.of(buildVariant(variantId, scenario.variantActive())));

		List<PromotionResponse> result = promotionService.listPromotions(scenario.includeInactive());

		assertEquals(scenario.expectedPromotions(), result.size());
		if (scenario.expectedPromotions() > 0) {
			assertEquals(scenario.expectedItems(), result.get(0).items().size());
		}
	}

	@Test
	@DisplayName("P05 - A ordem das promoções e dos produtos é preservada na resposta")
	void listPromotions_ShouldPreserveOrder() {
		Promotion first = buildPromotion("Primeira", "primeira", 0);
		Promotion second = buildPromotion("Segunda", "segunda", 1);
		UUID firstVariant = UUID.randomUUID();
		UUID secondVariant = UUID.randomUUID();
		when(promotionRepository.findAllOrdered()).thenReturn(List.of(first, second));
		when(promotionRepository.findItemsByPromotionId(first.getId()))
				.thenReturn(List.of(buildItem(first.getId(), firstVariant, 0)));
		when(promotionRepository.findItemsByPromotionId(second.getId()))
				.thenReturn(List.of(buildItem(second.getId(), secondVariant, 0)));
		when(variantGateway.findAllByIds(anyList()))
				.thenReturn(List.of(buildVariant(secondVariant, true), buildVariant(firstVariant, true)));

		List<PromotionResponse> result = promotionService.listPromotions(true);

		assertEquals(2, result.size());
		assertEquals("Primeira", result.get(0).name());
		assertEquals("Segunda", result.get(1).name());
		assertEquals(0, result.get(0).position());
		assertEquals(1, result.get(1).position());
	}

	@Test
	@DisplayName("P06 - Criar promoção gera slug e posição contínua")
	void create_ShouldGenerateSlugAndPosition() {
		when(promotionRepository.findAllOrdered())
				.thenReturn(List.of(buildPromotion("Existente", "existente", 0)));
		when(promotionRepository.findBySlug("promocao-de-inverno")).thenReturn(Optional.empty());
		when(promotionRepository.save(any(Promotion.class))).thenAnswer(invocation -> invocation.getArgument(0));
		lenient().when(promotionRepository.findItemsByPromotionId(any(UUID.class))).thenReturn(List.of());

		PromotionResponse result = promotionService.create(new CreatePromotionRequest("Promoção de Inverno"));

		assertEquals("Promoção de Inverno", result.name());
		assertEquals("promocao-de-inverno", result.slug());
		assertEquals(1, result.position());
		assertEquals(List.of(), result.items());
	}

	@Test
	@DisplayName("P07 - Nome repetido recebe sufixo no slug para manter a URL única")
	void create_ShouldDisambiguateDuplicatedSlug() {
		when(promotionRepository.findAllOrdered()).thenReturn(List.of());
		when(promotionRepository.findBySlug("promo")).thenReturn(Optional.of(buildPromotion("Promo", "promo", 0)));
		when(promotionRepository.findBySlug("promo-2")).thenReturn(Optional.empty());
		when(promotionRepository.save(any(Promotion.class))).thenAnswer(invocation -> invocation.getArgument(0));
		lenient().when(promotionRepository.findItemsByPromotionId(any(UUID.class))).thenReturn(List.of());

		PromotionResponse result = promotionService.create(new CreatePromotionRequest("Promo!"));

		assertEquals("promo-2", result.slug());
	}

	@Test
	@DisplayName("P08 - Renomear preserva o slug e a posição da promoção")
	void rename_ShouldKeepSlugAndPosition() {
		Promotion promotion = buildPromotion("Nome Antigo", "nome-antigo", 2);
		when(promotionRepository.findById(promotion.getId())).thenReturn(Optional.of(promotion));
		when(promotionRepository.save(any(Promotion.class))).thenAnswer(invocation -> invocation.getArgument(0));
		lenient().when(promotionRepository.findItemsByPromotionId(promotion.getId())).thenReturn(List.of());

		PromotionResponse result = promotionService.rename(promotion.getId(), new UpdatePromotionRequest("Nome Novo"));

		assertEquals("Nome Novo", result.name());
		assertEquals("nome-antigo", result.slug());
		assertEquals(2, result.position());
	}

	@Test
	@DisplayName("P09 - Excluir promoção fecha as posições restantes")
	void delete_ShouldClosePositionGaps() {
		Promotion target = buildPromotion("Alvo", "alvo", 0);
		Promotion second = buildPromotion("Segunda", "segunda", 1);
		Promotion third = buildPromotion("Terceira", "terceira", 2);
		when(promotionRepository.findById(target.getId())).thenReturn(Optional.of(target));
		when(promotionRepository.findAllOrdered()).thenReturn(List.of(target, second, third));

		promotionService.delete(target.getId());

		verify(promotionRepository).delete(target);
		ArgumentCaptor<List<Promotion>> captor = ArgumentCaptor.forClass(List.class);
		verify(promotionRepository).saveAll(captor.capture());
		assertEquals(List.of(0, 1), captor.getValue().stream().map(Promotion::getPosition).toList());
	}

	record ReorderScenario(String description, List<UUID> requestedIds, boolean expectError) {
	}

	static Stream<ReorderScenario> reorderScenarios() {
		return Stream.of(
				new ReorderScenario("P10 - Reordenação válida", List.of(SECOND_ID, FIRST_ID), false),
				new ReorderScenario("P11 - Ids repetidos são ignorados", List.of(FIRST_ID, FIRST_ID, SECOND_ID), false),
				new ReorderScenario("P12 - Id desconhecido aborta sem gravar", List.of(FIRST_ID, UNKNOWN_ID), true));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("reorderScenarios")
	@DisplayName("reorder() - valida os ids e persiste a nova ordem")
	void reorder_ShouldValidateAndPersist(ReorderScenario scenario) {
		Promotion first = buildPromotion("Primeira", "primeira", 0);
		first.setId(FIRST_ID);
		Promotion second = buildPromotion("Segunda", "segunda", 1);
		second.setId(SECOND_ID);
		when(promotionRepository.findAllOrdered()).thenReturn(List.of(first, second));
		lenient().when(promotionRepository.findItemsByPromotionId(any(UUID.class))).thenReturn(List.of());

		if (scenario.expectError()) {
			assertThrows(NotFoundException.class,
					() -> promotionService.reorder(new ReorderPromotionsRequest(scenario.requestedIds())));
			verify(promotionRepository, never()).saveAll(anyList());
			return;
		}

		List<PromotionResponse> result = promotionService.reorder(new ReorderPromotionsRequest(scenario.requestedIds()));

		assertEquals(scenario.requestedIds().stream().distinct().count(), result.size());
		for (int index = 0; index < result.size(); index++) {
			assertEquals(index, result.get(index).position());
		}
		assertEquals(second.getId().equals(scenario.requestedIds().get(0)) ? "Segunda" : "Primeira",
				result.get(0).name());
		verify(promotionRepository).saveAll(anyList());
	}

	record ItemsScenario(String description, List<UUID> requestedIds, List<UUID> existingIds, boolean expectError,
			int expectedCount) {
	}

	static Stream<ItemsScenario> itemsScenarios() {
		UUID known = UUID.randomUUID();
		UUID otherKnown = UUID.randomUUID();
		UUID unknown = UUID.randomUUID();
		return Stream.of(
				new ItemsScenario("P13 - Substitui os produtos da promoção", List.of(known), List.of(known), false, 1),
				new ItemsScenario("P14 - Ids repetidos são removidos", List.of(known, known), List.of(known), false, 1),
				new ItemsScenario("P15 - Variante inexistente não apaga a lista anterior", List.of(unknown), List.of(known),
						true, 0),
				new ItemsScenario("P16 - Lista vazia remove todos os produtos", List.of(), List.of(known), false, 0));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("itemsScenarios")
	@DisplayName("replaceItems() - valida variantes antes de apagar e reenumera as posições")
	void replaceItems_ShouldValidateAndPersist(ItemsScenario scenario) {
		Promotion promotion = buildPromotion("Promoção", "promocao", 0);
		when(promotionRepository.findById(promotion.getId())).thenReturn(Optional.of(promotion));
		lenient().when(variantGateway.findAllByIds(anyList())).thenAnswer(invocation -> {
			List<UUID> ids = invocation.getArgument(0);
			return ids.stream().filter(scenario.existingIds()::contains).map(id -> buildVariant(id, true)).toList();
		});

		if (scenario.expectError()) {
			assertThrows(NotFoundException.class,
					() -> promotionService.replaceItems(promotion.getId(), scenario.requestedIds()));
			verify(promotionRepository, never()).deleteItemsByPromotionId(promotion.getId());
			verify(promotionRepository, never()).saveItems(anyList());
			return;
		}

		PromotionResponse result = promotionService.replaceItems(promotion.getId(), scenario.requestedIds());

		assertEquals(scenario.expectedCount(), result.items().size());
		ArgumentCaptor<List<PromotionItem>> captor = ArgumentCaptor.forClass(List.class);
		verify(promotionRepository).saveItems(captor.capture());
		for (int index = 0; index < captor.getValue().size(); index++) {
			assertEquals(index, captor.getValue().get(index).getPosition());
		}
		if (scenario.requestedIds().stream().distinct().count() > 1) {
			assertNotEquals(captor.getValue().get(0).getVariantId(), captor.getValue().get(1).getVariantId());
		}
	}

	@Test
	@DisplayName("P17 - Busca pública por slug devolve a promoção com seus produtos")
	void getBySlugForStore_ShouldReturnPromotion() {
		Promotion promotion = buildPromotion("Promoção de Velas", "promocao-de-velas", 0);
		UUID variantId = UUID.randomUUID();
		when(promotionRepository.findBySlug("promocao-de-velas")).thenReturn(Optional.of(promotion));
		when(promotionRepository.findItemsByPromotionId(promotion.getId()))
				.thenReturn(List.of(buildItem(promotion.getId(), variantId, 0)));
		when(variantGateway.findAllByIds(anyList())).thenReturn(List.of(buildVariant(variantId, true)));

		PromotionResponse result = promotionService.getBySlugForStore("promocao-de-velas");

		assertEquals("Promoção de Velas", result.name());
		assertEquals(1, result.items().size());
	}

	@Test
	@DisplayName("P18 - Slug inexistente ou promoção sem produtos ativos retorna 404")
	void getBySlugForStore_ShouldRejectMissingOrEmptyPromotion() {
		Promotion emptyPromotion = buildPromotion("Vazia", "vazia", 0);
		when(promotionRepository.findBySlug("inexistente")).thenReturn(Optional.empty());
		when(promotionRepository.findBySlug("vazia")).thenReturn(Optional.of(emptyPromotion));
		when(promotionRepository.findItemsByPromotionId(emptyPromotion.getId())).thenReturn(List.of());

		assertThrows(NotFoundException.class, () -> promotionService.getBySlugForStore("inexistente"));
		assertThrows(NotFoundException.class, () -> promotionService.getBySlugForStore("vazia"));
	}

	/**
	 * Constrói uma promoção de domínio para os cenários.
	 *
	 * @param name
	 *            Nome da promoção.
	 * @param slug
	 *            Slug público da promoção.
	 * @param position
	 *            Posição do carrossel.
	 * @return Promoção de domínio.
	 */
	private Promotion buildPromotion(String name, String slug, int position) {
		return Promotion.create(name, slug, position);
	}

	/**
	 * Constrói um item de promoção para os cenários.
	 *
	 * @param promotionId
	 *            Id da promoção dona do item.
	 * @param variantId
	 *            Id da variante escolhida.
	 * @param position
	 *            Posição do item no carrossel.
	 * @return Item de domínio.
	 */
	private PromotionItem buildItem(UUID promotionId, UUID variantId, int position) {
		return PromotionItem.create(promotionId, variantId, position);
	}

	/**
	 * Constrói uma variante de catálogo para os cenários.
	 *
	 * @param variantId
	 *            Id da variante.
	 * @param active
	 *            Indica se a variante está ativa.
	 * @return Variante de domínio.
	 */
	private ProductVariant buildVariant(UUID variantId, boolean active) {
		return ProductVariant.builder().id(variantId).productId(UUID.randomUUID()).sku("SKU-" + variantId.toString()
				.substring(0, 8)).title("Produto").stock(10).active(active).price(new BigDecimal("49.90")).build();
	}
}
