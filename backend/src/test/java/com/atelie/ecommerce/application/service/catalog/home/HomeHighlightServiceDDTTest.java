package com.atelie.ecommerce.application.service.catalog.home;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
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

import com.atelie.ecommerce.application.dto.catalog.home.HomeHighlightResponse;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.HomeHighlight;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.HomeHighlightRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;

/**
 * Testes DDT do {@link HomeHighlightService}: regras de ordenação, deduplicação,
 * validação de variantes e idempotência da substituição da lista de destaques.
 */
@ExtendWith(MockitoExtension.class)
class HomeHighlightServiceDDTTest {

	@Mock
	private HomeHighlightRepository highlightRepository;

	@Mock
	private ProductVariantGateway variantGateway;

	@InjectMocks
	private HomeHighlightService homeHighlightService;

	record HighlightScenario(String description, int highlightCount, boolean includeInactive, boolean variantActive,
			int expectedSize) {
	}

	static Stream<HighlightScenario> listScenarios() {
		return Stream.of(
				new HighlightScenario("H01 - Sem destaques retorna lista vazia", 0, false, true, 0),
				new HighlightScenario("H02 - Variante ativa e visivel na vitrine", 1, false, true, 1),
				new HighlightScenario("H03 - Variante inativa e omitida na vitrine", 1, false, false, 0),
				new HighlightScenario("H04 - Variante inativa permanece no painel do admin", 1, true, false, 1));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("listScenarios")
	@DisplayName("listHighlights() - filtra e ordena os destaques")
	void listHighlights_ShouldApplyVisibilityRules(HighlightScenario scenario) {
		UUID variantId = UUID.randomUUID();
		List<HomeHighlight> stored = scenario.highlightCount() == 0 ? List.of()
				: List.of(HomeHighlight.create(variantId, 0));
		when(highlightRepository.findAllOrdered()).thenReturn(stored);
		lenient().when(variantGateway.findAllByIds(List.of(variantId)))
				.thenReturn(List.of(buildVariant(variantId, scenario.variantActive())));

		List<HomeHighlightResponse> result = homeHighlightService.listHighlights(scenario.includeInactive());

		assertEquals(scenario.expectedSize(), result.size());
		if (scenario.expectedSize() > 0) {
			assertEquals(variantId, result.get(0).variantId());
			assertEquals(0, result.get(0).position());
		}
	}

	@Test
	@DisplayName("H05 - A ordem dos destaques e preservada na resposta")
	void listHighlights_ShouldPreserveOrder() {
		UUID firstId = UUID.randomUUID();
		UUID secondId = UUID.randomUUID();
		when(highlightRepository.findAllOrdered()).thenReturn(List.of(HomeHighlight.create(firstId, 0),
				HomeHighlight.create(secondId, 1)));
		when(variantGateway.findAllByIds(anyList())).thenReturn(List.of(buildVariant(secondId, true),
				buildVariant(firstId, true)));

		List<HomeHighlightResponse> result = homeHighlightService.listHighlights(true);

		assertEquals(2, result.size());
		assertEquals(firstId, result.get(0).variantId());
		assertEquals(secondId, result.get(1).variantId());
		assertEquals(0, result.get(0).position());
		assertEquals(1, result.get(1).position());
	}

	record ReplaceScenario(String description, List<UUID> requestedIds, List<UUID> existingIds,
			Class<? extends Exception> expectedErrorType) {
	}

	static Stream<ReplaceScenario> replaceScenarios() {
		UUID knownId = UUID.randomUUID();
		UUID otherKnownId = UUID.randomUUID();
		UUID unknownId = UUID.randomUUID();
		return Stream.of(
				new ReplaceScenario("H06 - Lista valida e persistida", List.of(knownId), List.of(knownId), null),
				new ReplaceScenario("H07 - Ids duplicados sao removidos", List.of(knownId, knownId), List.of(knownId),
						null),
				new ReplaceScenario("H08 - Ordem preservada com repetidos", List.of(knownId, otherKnownId, knownId),
						List.of(knownId, otherKnownId), null),
				new ReplaceScenario("H09 - Variante inexistente retorna 404", List.of(unknownId), List.of(), 
						NotFoundException.class),
				new ReplaceScenario("H10 - Lista vazia remove todos os destaques", List.of(), List.of(), null));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("replaceScenarios")
	@DisplayName("replaceHighlights() - substitui a lista de destaques")
	void replaceHighlights_ShouldValidateAndPersist(ReplaceScenario scenario) {
		lenient().when(variantGateway.findAllByIds(anyList())).thenAnswer(invocation -> {
			List<UUID> ids = invocation.getArgument(0);
			return ids.stream().filter(scenario.existingIds()::contains).map(id -> buildVariant(id, true)).toList();
		});
		lenient().when(highlightRepository.findAllOrdered()).thenReturn(List.of());

		if (scenario.expectedErrorType() != null) {
			assertThrows(scenario.expectedErrorType(),
					() -> homeHighlightService.replaceHighlights(scenario.requestedIds()));
			verify(highlightRepository, never()).deleteAll();
			return;
		}

		homeHighlightService.replaceHighlights(scenario.requestedIds());

		verify(highlightRepository, times(1)).deleteAll();
		ArgumentCaptor<List<HomeHighlight>> captor = ArgumentCaptor.forClass(List.class);
		verify(highlightRepository, times(1)).saveAll(captor.capture());
		List<HomeHighlight> persisted = captor.getValue();
		assertEquals(scenario.requestedIds().stream().distinct().count(), persisted.size());
		for (int index = 0; index < persisted.size(); index++) {
			assertEquals(index, persisted.get(index).getPosition());
		}
	}

	@Test
	@DisplayName("H11 - Substituicao e idempotente: a mesma lista produz o mesmo resultado")
	void replaceHighlights_ShouldBeIdempotent() {
		UUID variantId = UUID.randomUUID();
		when(variantGateway.findAllByIds(anyList())).thenReturn(List.of(buildVariant(variantId, true)));
		when(highlightRepository.findAllOrdered()).thenReturn(List.of(HomeHighlight.create(variantId, 0)));

		List<HomeHighlightResponse> first = homeHighlightService.replaceHighlights(List.of(variantId));
		List<HomeHighlightResponse> second = homeHighlightService.replaceHighlights(List.of(variantId));

		assertEquals(first.size(), second.size());
		assertEquals(first.get(0).variantId(), second.get(0).variantId());
		assertEquals(first.get(0).position(), second.get(0).position());
	}

	@Test
	@DisplayName("H12 - Destaque responde os dados completos da variante para a vitrine")
	void listHighlights_ShouldExposeVariantData() {
		UUID variantId = UUID.randomUUID();
		ProductVariant variant = buildVariant(variantId, true);
		variant.setTitle("Vela Vermelha");
		variant.setSlug("vela-vermelha");
		variant.setColor("Vermelho");
		variant.setSize("P");
		variant.setPrice(new BigDecimal("49.90"));
		when(highlightRepository.findAllOrdered()).thenReturn(List.of(HomeHighlight.create(variantId, 3)));
		when(variantGateway.findAllByIds(anyList())).thenReturn(List.of(variant));

		List<HomeHighlightResponse> result = homeHighlightService.listHighlights(false);

		assertEquals(1, result.size());
		HomeHighlightResponse highlight = result.get(0);
		assertEquals("Vela Vermelha", highlight.title());
		assertEquals("vela-vermelha", highlight.slug());
		assertEquals("Vermelho", highlight.color());
		assertEquals("P", highlight.size());
		assertEquals(new BigDecimal("49.90"), highlight.price());
		assertEquals(3, highlight.position());
		assertTrue(highlight.active());
	}

	/**
	 * Constroi uma variante de domínio para os cenários.
	 *
	 * @param variantId
	 *            Id da variante.
	 * @param active
	 *            Indica se a variante está ativa.
	 * @return Variante de domínio.
	 */
	private ProductVariant buildVariant(UUID variantId, boolean active) {
		return ProductVariant.builder().id(variantId).productId(UUID.randomUUID()).sku("SKU-" + variantId.toString()
				.substring(0, 8)).title("Produto").stock(10).active(active).build();
	}
}
