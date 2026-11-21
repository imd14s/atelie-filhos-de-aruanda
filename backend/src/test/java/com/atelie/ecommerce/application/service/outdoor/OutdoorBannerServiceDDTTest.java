package com.atelie.ecommerce.application.service.outdoor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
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

import com.atelie.ecommerce.application.dto.outdoor.CreateOutdoorBannerRequest;
import com.atelie.ecommerce.application.dto.outdoor.OutdoorBannerResponse;
import com.atelie.ecommerce.application.dto.outdoor.ReorderOutdoorBannersRequest;
import com.atelie.ecommerce.application.dto.outdoor.UpdateOutdoorBannerRequest;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.outdoor.model.OutdoorBanner;
import com.atelie.ecommerce.domain.outdoor.model.OutdoorLinkType;
import com.atelie.ecommerce.domain.outdoor.repository.OutdoorBannerRepository;

/**
 * Testes DDT da curadoria do outdoor: ordem, destino do clique, visibilidade
 * na vitrine, validação de variante/URL e ausência de limite de banners.
 */
@ExtendWith(MockitoExtension.class)
class OutdoorBannerServiceDDTTest {

	@Mock
	private OutdoorBannerRepository bannerRepository;

	@Mock
	private ProductVariantGateway variantGateway;

	@InjectMocks
	private OutdoorBannerService outdoorBannerService;

	record ListScenario(String description, int bannerCount, boolean variantActive, boolean variantExists,
			String linkType, String customUrl, int expectedStoreSize, String expectedLink, boolean expectedExternal) {
	}

	static Stream<ListScenario> listScenarios() {
		return Stream.of(
				new ListScenario("O01 - Nenhum banner salvo não exibe nada", 0, true, true, "VARIANT", null, 0, null,
						false),
				new ListScenario("O02 - Variante ativa vira link de produto", 1, true, true, "VARIANT", null, 1,
						"/produto/vela-vermelha", false),
				new ListScenario("O03 - URL interna é linkada sem abrir nova aba", 1, true, true, "CUSTOM_URL",
						"/blog/velas", 1, "/blog/velas", false),
				new ListScenario("O04 - URL externa abre em nova aba", 1, true, true, "CUSTOM_URL",
						"https://example.com/velas", 1, "https://example.com/velas", true),
				new ListScenario("O05 - Variante inativa não aparece na vitrine", 1, false, true, "VARIANT", null, 0,
						null, false),
				new ListScenario("O06 - Variante removida não aparece na vitrine", 1, true, false, "VARIANT", null, 0,
						null, false),
				new ListScenario("O07 - Sem limite: 25 banners são listados", 25, true, true, "CUSTOM_URL", "/blog",
						25, "/blog", false));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("listScenarios")
	@DisplayName("listForStore() - aplica visibilidade e resolve o destino do clique")
	void listForStore_ShouldResolveLinksAndVisibility(ListScenario scenario) {
		UUID variantId = UUID.randomUUID();
		List<OutdoorBanner> stored = new ArrayList<>();
		for (int position = 0; position < scenario.bannerCount(); position++) {
			stored.add(buildBanner(variantId, position, scenario.linkType(), scenario.customUrl()));
		}
		when(bannerRepository.findAllOrdered()).thenReturn(stored);
		lenient().when(variantGateway.findAllByIds(anyList())).thenAnswer(invocation -> {
			List<UUID> ids = invocation.getArgument(0);
			if (!scenario.variantExists()) {
				return List.of();
			}
			return ids.stream().map(id -> buildVariant(id, scenario.variantActive())).toList();
		});

		List<OutdoorBannerResponse> result = outdoorBannerService.listForStore();

		assertEquals(scenario.expectedStoreSize(), result.size());
		if (scenario.expectedStoreSize() > 0) {
			OutdoorBannerResponse first = result.get(0);
			assertEquals(scenario.expectedLink(), first.linkUrl());
			assertEquals(scenario.expectedExternal(), first.externalLink());
			assertEquals("Vela Vermelha", first.altText());
		}
	}

	@Test
	@DisplayName("O08 - O painel mostra banners mesmo com variante inativa")
	void listForAdmin_ShouldIncludeInactiveVariants() {
		UUID variantId = UUID.randomUUID();
		when(bannerRepository.findAllOrdered()).thenReturn(List.of(buildBanner(variantId, 0, "VARIANT", null)));
		lenient().when(variantGateway.findAllByIds(anyList()))
				.thenReturn(List.of(buildVariant(variantId, false)));

		assertEquals(1, outdoorBannerService.listForAdmin().size());
	}

	record SaveScenario(String description, String linkType, UUID variantId, String customUrl,
			boolean variantExists, Class<? extends Exception> expectedErrorType) {
	}

	static Stream<SaveScenario> saveScenarios() {
		UUID knownId = UUID.randomUUID();
		UUID unknownId = UUID.randomUUID();
		return Stream.of(
				new SaveScenario("O09 - Cria banner apontando para variante", "VARIANT", knownId, null, true, null),
				new SaveScenario("O10 - Cria banner com URL válida", "CUSTOM_URL", null, "/blog/velas", true, null),
				new SaveScenario("O11 - Variante inexistente não é gravada", "VARIANT", unknownId, null, false,
						NotFoundException.class),
				new SaveScenario("O12 - URL inválida não é gravada", "CUSTOM_URL", null, "javascript:alert(1)", true,
						IllegalArgumentException.class));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("saveScenarios")
	@DisplayName("create() - valida o destino antes de gravar")
	void create_ShouldValidateTargetBeforeSaving(SaveScenario scenario) {
		lenient().when(bannerRepository.findAllOrdered()).thenReturn(List.of());
		lenient().when(variantGateway.findById(any())).thenAnswer(invocation -> {
			UUID requestedId = invocation.getArgument(0);
			return scenario.variantExists() && requestedId.equals(scenario.variantId())
					? Optional.of(buildVariant(requestedId, true))
					: Optional.empty();
		});

		CreateOutdoorBannerRequest request = new CreateOutdoorBannerRequest("Velas", null, "desktop.png", "mobile.png",
				OutdoorLinkType.valueOf(scenario.linkType()), scenario.variantId(), scenario.customUrl());

		if (scenario.expectedErrorType() != null) {
			assertThrows(scenario.expectedErrorType(), () -> outdoorBannerService.create(request));
			verify(bannerRepository, never()).save(any());
			return;
		}

		OutdoorBannerResponse response = outdoorBannerService.create(request);
		assertEquals(0, response.position());
		verify(bannerRepository, times(1)).save(any());
	}

	@Test
	@DisplayName("O13 - Atualização de banner inexistente retorna 404")
	void update_ShouldRejectUnknownBanner() {
		UUID unknownId = UUID.randomUUID();
		when(bannerRepository.findById(unknownId)).thenReturn(Optional.empty());
		UpdateOutdoorBannerRequest request = new UpdateOutdoorBannerRequest("Velas", null, "desktop.png", "mobile.png",
				OutdoorLinkType.CUSTOM_URL, null, "/blog");

		assertThrows(NotFoundException.class, () -> outdoorBannerService.update(unknownId, request));
		verify(bannerRepository, never()).save(any());
	}

	@Test
	@DisplayName("O14 - Exclusão de banner inexistente retorna 404")
	void delete_ShouldRejectUnknownBanner() {
		UUID unknownId = UUID.randomUUID();
		when(bannerRepository.findById(unknownId)).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> outdoorBannerService.delete(unknownId));
		verify(bannerRepository, never()).delete(any());
	}

	@Test
	@DisplayName("O15 - Reordenação deduplica e preserva a ordem informada")
	void reorder_ShouldPreserveOrderAndRemoveDuplicates() {
		UUID variantId = UUID.randomUUID();
		List<OutdoorBanner> stored = List.of(buildBanner(variantId, 0, "CUSTOM_URL", "/a"),
				buildBanner(variantId, 1, "CUSTOM_URL", "/b"));
		when(bannerRepository.findAllOrdered()).thenReturn(stored);
		UUID firstId = stored.get(0).getId();
		UUID secondId = stored.get(1).getId();

		outdoorBannerService.reorder(new ReorderOutdoorBannersRequest(List.of(secondId, firstId, secondId)));

		ArgumentCaptor<List<OutdoorBanner>> captor = ArgumentCaptor.forClass(List.class);
		verify(bannerRepository).saveAll(captor.capture());
		assertEquals(2, captor.getValue().size());
		assertEquals(secondId, captor.getValue().get(0).getId());
		assertEquals(0, captor.getValue().get(0).getPosition());
		assertEquals(firstId, captor.getValue().get(1).getId());
		assertEquals(1, captor.getValue().get(1).getPosition());
	}

	@Test
	@DisplayName("O16 - Reordenação com id desconhecido não altera nada")
	void reorder_ShouldRejectUnknownBanner() {
		UUID knownId = UUID.randomUUID();
		UUID unknownId = UUID.randomUUID();
		when(bannerRepository.findAllOrdered()).thenReturn(List.of(buildBanner(knownId, 0, "CUSTOM_URL", "/a")));

		assertThrows(NotFoundException.class,
				() -> outdoorBannerService.reorder(new ReorderOutdoorBannersRequest(List.of(unknownId))));
		verify(bannerRepository, never()).saveAll(anyList());
	}

	@Test
	@DisplayName("O17 - Banner com URL personalizada usa o texto alternativo informado")
	void create_ShouldKeepCustomAltText() {
		when(bannerRepository.findAllOrdered()).thenReturn(List.of());
		CreateOutdoorBannerRequest request = new CreateOutdoorBannerRequest("Velas", "Velas artesanais", "desktop.png",
				"mobile.png", OutdoorLinkType.CUSTOM_URL, null, "https://example.com/velas");

		OutdoorBannerResponse response = outdoorBannerService.create(request);

		assertEquals("Velas artesanais", response.altText());
		assertFalse(response.linkUrl().isBlank());
		assertTrue(response.externalLink());
	}

	@Test
	@DisplayName("O18 - Variante sem slug direciona ao catálogo /produtos")
	void listForStore_ShouldFallbackToCatalogWhenVariantHasNoSlug() {
		UUID variantId = UUID.randomUUID();
		when(bannerRepository.findAllOrdered())
				.thenReturn(List.of(buildBanner(variantId, 0, "VARIANT", null)));
		when(variantGateway.findAllByIds(anyList())).thenReturn(List.of(buildVariantWithoutSlug(variantId)));

		List<OutdoorBannerResponse> result = outdoorBannerService.listForStore();

		assertEquals(1, result.size());
		assertEquals("/produtos", result.get(0).linkUrl());
		assertFalse(result.get(0).externalLink());
	}

	/**
	 * Monta um banner de domínio para os cenários.
	 *
	 * @param variantId
	 *            Id da variante vinculada (pode ser nulo).
	 * @param position
	 *            Posição do banner.
	 * @param linkType
	 *            Tipo de destino em texto.
	 * @param customUrl
	 *            URL personalizada (pode ser nula).
	 * @return Banner de domínio.
	 */
	private OutdoorBanner buildBanner(UUID variantId, int position, String linkType, String customUrl) {
		OutdoorBanner banner = OutdoorBanner.create("Velas", null, "desktop.png", "mobile.png",
				OutdoorLinkType.valueOf(linkType), variantId, customUrl, position);
		return banner;
	}

	/**
	 * Monta uma variante de domínio para os cenários.
	 *
	 * @param variantId
	 *            Id da variante.
	 * @param active
	 *            Indica se a variante está ativa.
	 * @return Variante de domínio.
	 */
	private ProductVariant buildVariant(UUID variantId, boolean active) {
		ProductVariant variant = new ProductVariant();
		variant.setId(variantId);
		variant.setTitle("Vela Vermelha");
		variant.setSlug("vela-vermelha");
		variant.setActive(active);
		return variant;
	}

	/**
	 * Monta uma variante ativa sem slug para o cenário de fallback do outdoor.
	 *
	 * @param variantId
	 *            Id da variante.
	 * @return Variante sem slug público.
	 */
	private ProductVariant buildVariantWithoutSlug(UUID variantId) {
		ProductVariant variant = buildVariant(variantId, true);
		variant.setSlug(null);
		return variant;
	}
}
