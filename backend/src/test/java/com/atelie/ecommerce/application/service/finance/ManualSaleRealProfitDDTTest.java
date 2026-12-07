package com.atelie.ecommerce.application.service.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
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

import com.atelie.ecommerce.application.dto.finance.ManualSaleRequest;
import com.atelie.ecommerce.application.dto.finance.ManualSaleResponse;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.ExpenseGateway;
import com.atelie.ecommerce.domain.finance.gateway.FinanceSettingsGateway;
import com.atelie.ecommerce.domain.finance.gateway.ManualSaleGateway;
import com.atelie.ecommerce.domain.finance.gateway.SalesChannelGateway;
import com.atelie.ecommerce.domain.finance.gateway.SalesOriginGateway;
import com.atelie.ecommerce.domain.finance.model.ManualSale;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;
import com.atelie.ecommerce.domain.finance.model.SalePaymentMethod;
import com.atelie.ecommerce.domain.finance.model.SalesChannel;
import com.atelie.ecommerce.domain.finance.model.SalesChannelFee;
import com.atelie.ecommerce.domain.finance.model.SalesChannelFeeType;
import com.atelie.ecommerce.domain.finance.model.SalesOrigin;

/**
 * DDT da venda manual com lucro real: o lucro vem do preço praticado, do custo
 * do produto e das taxas da forma de pagamento e do canal — nunca de uma margem
 * informada.
 */
@DisplayName("[DDT] Venda manual com lucro real")
class ManualSaleRealProfitDDTTest {

	private static final UUID FAIR_ID = UUID.randomUUID();
	private static final UUID MARKETPLACE_ORIGIN_ID = UUID.randomUUID();
	private static final UUID CHANNEL_ID = UUID.randomUUID();

	private FinanceService service;
	private SalesChannelGateway channelGateway;

	/**
	 * Monta o serviço: taxas padrão da empresa, origem FEIRA sem canal e origem
	 * MERCADO LIVRE ligada a um canal com 15% + R$ 1,50.
	 */
	@BeforeEach
	void setUp() {
		ManualSaleGateway saleGateway = mock(ManualSaleGateway.class);
		SalesOriginGateway originGateway = mock(SalesOriginGateway.class);
		PricingSettingsService settingsService = mock(PricingSettingsService.class);
		channelGateway = mock(SalesChannelGateway.class);
		when(saleGateway.save(any())).thenAnswer(invocation -> {
			ManualSale sale = invocation.getArgument(0);
			return sale.id() != null ? sale : copyWithId(sale);
		});
		when(originGateway.findById(FAIR_ID)).thenReturn(Optional.of(new SalesOrigin(FAIR_ID, "FEIRA", true)));
		when(originGateway.findById(MARKETPLACE_ORIGIN_ID))
				.thenReturn(Optional.of(new SalesOrigin(MARKETPLACE_ORIGIN_ID, "MERCADO LIVRE", true, CHANNEL_ID)));
		when(channelGateway.findById(CHANNEL_ID)).thenReturn(Optional.of(new SalesChannel(CHANNEL_ID,
				"Mercado Livre", true, null,
				List.of(new SalesChannelFee(null, "Comissão", SalesChannelFeeType.PERCENT, new BigDecimal("0.15"), null),
						new SalesChannelFee(null, "Tarifa", SalesChannelFeeType.FIXED, null, new BigDecimal("1.50"))),
				null, null)));
		when(settingsService.currentSettings()).thenReturn(PricingSettings.defaults());
		service = new FinanceService(saleGateway, mock(ExpenseGateway.class), originGateway,
				mock(FinanceSettingsGateway.class), mock(InventoryService.class), mock(AuditService.class),
				settingsService, channelGateway);
	}

	/**
	 * Cenários: preço, quantidade, custo, pagamento, origem e resultados.
	 *
	 * @return argumentos
	 */
	static Stream<Arguments> sales() {
		return Stream.of(
				Arguments.of("VM01: feira em dinheiro a R$ 25", "25.00", 1, "7.21", SalePaymentMethod.CASH, FAIR_ID,
						"2.00", "15.79", "0.6316"),
				Arguments.of("VM02: feira no cartão a R$ 15", "15.00", 1, "7.21", SalePaymentMethod.CARD, FAIR_ID,
						"1.95", "5.84", "0.3893"),
				Arguments.of("VM03: PIX cobra a taxa de pagamento", "25.00", 1, "7.21", SalePaymentMethod.PIX, FAIR_ID,
						"3.25", "14.54", "0.5816"),
				Arguments.of("VM04: outra forma não cobra taxa de pagamento", "25.00", 1, "7.21",
						SalePaymentMethod.OTHER, FAIR_ID, "2.00", "15.79", "0.6316"),
				Arguments.of("VM05: origem ligada ao canal soma as taxas do canal", "30.00", 1, "7.21",
						SalePaymentMethod.CARD, MARKETPLACE_ORIGIN_ID, "9.90", "12.89", "0.4297"));
	}

	/**
	 * Calcula e guarda custos variáveis, lucro e margem realizada.
	 *
	 * @param label            cenário
	 * @param unitPrice        preço unitário
	 * @param quantity         quantidade
	 * @param unitCost         custo unitário
	 * @param payment          forma de pagamento
	 * @param originId         origem
	 * @param expectedVariable custos variáveis esperados
	 * @param expectedProfit   lucro esperado
	 * @param expectedMargin   margem esperada
	 */
	@ParameterizedTest(name = "{0}")
	@MethodSource("sales")
	void createsSaleWithRealProfit(String label, String unitPrice, int quantity, String unitCost,
			SalePaymentMethod payment, UUID originId, String expectedVariable, String expectedProfit,
			String expectedMargin) {
		ManualSaleResponse response = service.createSale(request(unitPrice, quantity, unitCost, payment, originId),
				null);

		assertEquals(new BigDecimal(unitCost), response.unitCost(), label);
		assertEquals(payment, response.paymentMethod(), label);
		assertEquals(new BigDecimal(expectedVariable), response.variableCosts(), label + " custos variáveis");
		assertEquals(new BigDecimal(expectedProfit), response.profit(), label + " lucro");
		assertEquals(new BigDecimal(expectedMargin), response.realizedMargin(), label + " margem");
		assertNull(response.estimatedProfit(), label + " sem lucro estimado por margem");
	}

	/** VM06: sem custo, a venda fica como "custo não informado". */
	@Test
	@DisplayName("VM06: venda sem custo fica sem lucro (custo não informado)")
	void saleWithoutCostHasNoProfit() {
		ManualSaleResponse response = service.createSale(request("25.00", 1, null, SalePaymentMethod.CASH, FAIR_ID),
				null);

		assertNull(response.unitCost());
		assertNull(response.profit());
		assertNull(response.realizedMargin());
		assertEquals(new BigDecimal("25.00"), response.grossValue());
	}

	/** VM07: canal removido depois de ligado: recusa em vez de calcular errado. */
	@Test
	@DisplayName("VM07: canal ligado inexistente é recusado")
	void missingChannelIsRejected() {
		when(channelGateway.findById(CHANNEL_ID)).thenReturn(Optional.empty());

		assertThrows(NotFoundException.class, () -> service.createSale(
				request("30.00", 1, "7.21", SalePaymentMethod.CARD, MARKETPLACE_ORIGIN_ID), null));
	}

	/**
	 * Monta a requisição de venda sem variante (não mexe no estoque).
	 *
	 * @param unitPrice preço
	 * @param quantity  quantidade
	 * @param unitCost  custo (nulo = não informado)
	 * @param payment   forma de pagamento
	 * @param originId  origem
	 * @return requisição
	 */
	private static ManualSaleRequest request(String unitPrice, int quantity, String unitCost,
			SalePaymentMethod payment, UUID originId) {
		return new ManualSaleRequest(LocalDate.now(), quantity, null, "Vela Menina", null, null, null,
				new BigDecimal(unitPrice), originId, unitCost == null ? null : new BigDecimal(unitCost), payment,
				false, null);
	}

	/**
	 * Simula a gravação atribuindo um identificador.
	 *
	 * @param sale venda
	 * @return venda com identificador
	 */
	private static ManualSale copyWithId(ManualSale sale) {
		return new ManualSale(UUID.randomUUID(), sale.saleDate(), sale.quantity(), sale.variantId(),
				sale.productTitle(), sale.productSku(), sale.variantLabel(), sale.productImageUrl(), sale.unitPrice(),
				sale.grossValue(), sale.originId(), sale.originName(), sale.marginPercent(), sale.estimatedProfit(),
				sale.affectsStock(), sale.stockApplied(), sale.notes(), sale.createdBy(), sale.createdAt(),
				sale.unitCost(), sale.paymentMethod(), sale.rates(), sale.variableCosts(), sale.profit(),
				sale.realizedMargin());
	}
}
