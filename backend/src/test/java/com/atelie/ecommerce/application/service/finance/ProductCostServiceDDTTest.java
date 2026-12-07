package com.atelie.ecommerce.application.service.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

import com.atelie.ecommerce.application.dto.finance.ProductCostRequest;
import com.atelie.ecommerce.application.dto.finance.ProductCostResponse;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.PricingRecipeGateway;
import com.atelie.ecommerce.domain.finance.gateway.ProductCostGateway;
import com.atelie.ecommerce.domain.finance.model.PricingRecipe;
import com.atelie.ecommerce.domain.finance.model.PricingRecipeItem;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;
import com.atelie.ecommerce.domain.finance.model.ProductCost;
import com.atelie.ecommerce.domain.finance.model.ProductCostHistory;
import com.atelie.ecommerce.domain.finance.model.ProductCostType;

/**
 * DDT do custo dos produtos do catálogo: produção (ficha) ou revenda (compra),
 * em histórico, sem alterar o preço do produto.
 */
@DisplayName("[DDT] Custo dos produtos")
class ProductCostServiceDDTTest {

	private static final UUID VARIANT_ID = UUID.randomUUID();
	private static final UUID RECIPE_ID = UUID.randomUUID();

	private ProductCostGateway costGateway;
	private PricingRecipeGateway recipeGateway;
	private ProductVariantGateway variantGateway;
	private PricingSettingsService settingsService;
	private ProductCostService service;

	/**
	 * Monta o serviço com dependências simuladas: variante a R$ 25,00 e ficha
	 * VELA MENINA (custo 7,2065 → 7,21).
	 */
	@BeforeEach
	void setUp() {
		costGateway = mock(ProductCostGateway.class);
		recipeGateway = mock(PricingRecipeGateway.class);
		variantGateway = mock(ProductVariantGateway.class);
		settingsService = mock(PricingSettingsService.class);
		service = new ProductCostService(costGateway, recipeGateway, variantGateway, settingsService,
				mock(AuditService.class));
		ProductVariant variant = new ProductVariant();
		variant.setId(VARIANT_ID);
		variant.setTitle("Vela Menina");
		variant.setPrice(new BigDecimal("25.00"));
		when(variantGateway.findById(VARIANT_ID)).thenReturn(Optional.of(variant));
		when(variantGateway.findAllByIds(any())).thenReturn(List.of(variant));
		when(recipeGateway.findById(RECIPE_ID)).thenReturn(Optional.of(velaMenina()));
		when(settingsService.currentSettings()).thenReturn(PricingSettings.defaults());
		when(costGateway.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(costGateway.findCurrentByVariantIds(any())).thenReturn(List.of());
	}

	/**
	 * Cenários válidos de cadastro de custo.
	 *
	 * @return tipo, ficha, custo de compra e custo unitário esperado
	 */
	static Stream<Arguments> validCosts() {
		return Stream.of(
				Arguments.of("PC01: produção usa o custo da ficha", ProductCostType.PRODUCTION, true, null, "7.21"),
				Arguments.of("PC02: revenda usa o custo de compra", ProductCostType.RESALE, false, "12.50", "12.50"),
				Arguments.of("PC03: revenda arredonda para centavos", ProductCostType.RESALE, false, "3.333",
						"3.33"));
	}

	/**
	 * Grava o custo resolvido e devolve lucro e margem no preço atual.
	 *
	 * @param label        cenário
	 * @param type         tipo de custo
	 * @param withRecipe   envia a ficha
	 * @param purchaseCost custo de compra
	 * @param expectedUnit custo unitário esperado
	 */
	@ParameterizedTest(name = "{0}")
	@MethodSource("validCosts")
	void savesResolvedCost(String label, ProductCostType type, boolean withRecipe, String purchaseCost,
			String expectedUnit) {
		ProductCostRequest request = new ProductCostRequest(type, withRecipe ? RECIPE_ID : null,
				purchaseCost == null ? null : new BigDecimal(purchaseCost));

		ProductCostResponse response = service.save(VARIANT_ID, request, null);

		ArgumentCaptor<ProductCost> saved = ArgumentCaptor.forClass(ProductCost.class);
		verify(costGateway).save(saved.capture());
		assertEquals(new BigDecimal(expectedUnit), saved.getValue().unitCost(), label);
		assertEquals(type, saved.getValue().costType(), label);
		assertEquals(new BigDecimal(expectedUnit), response.unitCost(), label);
		assertEquals(new BigDecimal("25.00"), response.price(), label + " preço não muda");
	}

	/** PC04: lucro e margem no preço atual seguem a venda no site. */
	@Test
	@DisplayName("PC04: custo 7,21 a R$ 25,00 no site → lucro 13,34 (53,36%)")
	void unitProfitAtCurrentPrice() {
		ProductCostResponse response = service.save(VARIANT_ID,
				new ProductCostRequest(ProductCostType.PRODUCTION, RECIPE_ID, null), null);

		// 25 − 7,21 − (25 × 13% + 1,20) = 13,34
		assertEquals(new BigDecimal("13.34"), response.unitProfit());
		assertEquals(new BigDecimal("0.5336"), response.realizedMargin());
	}

	/**
	 * Cenários inválidos.
	 *
	 * @return requisição e exceção esperada
	 */
	static Stream<Arguments> invalidCosts() {
		return Stream.of(
				Arguments.of("PC05: produção sem ficha", new ProductCostRequest(ProductCostType.PRODUCTION, null, null),
						BusinessException.class),
				Arguments.of("PC06: revenda sem custo", new ProductCostRequest(ProductCostType.RESALE, null, null),
						BusinessException.class),
				Arguments.of("PC07: revenda com custo negativo",
						new ProductCostRequest(ProductCostType.RESALE, null, new BigDecimal("-1")),
						BusinessException.class),
				Arguments.of("PC08: ficha inexistente",
						new ProductCostRequest(ProductCostType.PRODUCTION, UUID.randomUUID(), null),
						NotFoundException.class),
				Arguments.of("PC09: tipo ausente", new ProductCostRequest(null, null, BigDecimal.ONE),
						BusinessException.class));
	}

	/**
	 * Recusa cadastros inválidos sem gravar nada.
	 *
	 * @param label    cenário
	 * @param request  requisição
	 * @param expected exceção esperada
	 */
	@ParameterizedTest(name = "{0}")
	@MethodSource("invalidCosts")
	void rejectsInvalidCost(String label, ProductCostRequest request, Class<? extends RuntimeException> expected) {
		assertThrows(expected, () -> service.save(VARIANT_ID, request, null), label);
		verify(costGateway, never()).save(any());
	}

	/** PC10: variante inexistente. */
	@Test
	@DisplayName("PC10: variante inexistente é recusada")
	void rejectsUnknownVariant() {
		UUID unknown = UUID.randomUUID();
		when(variantGateway.findById(unknown)).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> service.save(unknown,
				new ProductCostRequest(ProductCostType.RESALE, null, BigDecimal.ONE), null));
	}

	/** PC11: ficha recalculada grava nova linha só para variantes cujo custo mudou. */
	@Test
	@DisplayName("PC11: ficha recalculada gera novo custo só quando o valor muda")
	void recipeRecalculationAppendsHistory() {
		UUID unchanged = UUID.randomUUID();
		when(costGateway.findCurrentByRecipeId(RECIPE_ID)).thenReturn(List.of(
				cost(VARIANT_ID, "6.90"),
				cost(unchanged, "7.21")));

		service.refreshRecipeCosts(velaMenina(), null);

		ArgumentCaptor<ProductCost> saved = ArgumentCaptor.forClass(ProductCost.class);
		verify(costGateway, times(1)).save(saved.capture());
		assertEquals(VARIANT_ID, saved.getValue().variantId());
		assertEquals(new BigDecimal("7.21"), saved.getValue().unitCost());
	}

	/** PC12: custo vigente na data do pedido; antes do 1º custo vale o 1º. */
	@Test
	@DisplayName("PC12: pedido usa o custo vigente na data do pedido")
	void historyUsesCostOfOrderDate() {
		OffsetDateTime january = OffsetDateTime.parse("2026-01-10T10:00:00-03:00");
		OffsetDateTime march = OffsetDateTime.parse("2026-03-10T10:00:00-03:00");
		ProductCostHistory history = new ProductCostHistory(List.of(
				new ProductCost(null, VARIANT_ID, ProductCostType.RESALE, null, null, null, new BigDecimal("8.00"),
						march, null),
				new ProductCost(null, VARIANT_ID, ProductCostType.RESALE, null, null, null, new BigDecimal("5.00"),
						january, null)));

		assertEquals(new BigDecimal("5.00"), history.unitCostAt(VARIANT_ID, january.minusDays(30)));
		assertEquals(new BigDecimal("5.00"), history.unitCostAt(VARIANT_ID, march.minusDays(1)));
		assertEquals(new BigDecimal("8.00"), history.unitCostAt(VARIANT_ID, march.plusDays(1)));
		assertNull(history.unitCostAt(UUID.randomUUID(), march));
	}

	/**
	 * Ficha VELA MENINA: insumos 3,9065 + mão de obra 1,00 + fixo 0,60 +
	 * embalagem 1,70 = 7,2065.
	 *
	 * @return ficha
	 */
	private static PricingRecipe velaMenina() {
		PricingRecipeItem supplies = new PricingRecipeItem(null, UUID.randomUUID(), "Insumos", "un",
				new BigDecimal("3.9065"), BigDecimal.ONE, new BigDecimal("3.9065"));
		return new PricingRecipe(RECIPE_ID, "VELA MENINA", null, new BigDecimal("0.50"), new BigDecimal("1.00"),
				new BigDecimal("0.60"), new BigDecimal("1.70"), null, List.of(supplies), new BigDecimal("3.91"), null,
				null, List.of(), null, null);
	}

	/**
	 * Custo vigente ligado à ficha.
	 *
	 * @param variantId variante
	 * @param unitCost  custo
	 * @return custo
	 */
	private static ProductCost cost(UUID variantId, String unitCost) {
		return new ProductCost(UUID.randomUUID(), variantId, ProductCostType.PRODUCTION, RECIPE_ID, null, null,
				new BigDecimal(unitCost), OffsetDateTime.now().minusDays(5), null);
	}
}
