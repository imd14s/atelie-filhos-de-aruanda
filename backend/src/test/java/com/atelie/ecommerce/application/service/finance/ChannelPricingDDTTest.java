package com.atelie.ecommerce.application.service.finance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.domain.finance.model.ChannelPriceSuggestion;
import com.atelie.ecommerce.domain.finance.model.PricingCalculator;
import com.atelie.ecommerce.domain.finance.model.SalesChannel;
import com.atelie.ecommerce.domain.finance.model.SalesChannelFee;
import com.atelie.ecommerce.domain.finance.model.SalesChannelFeeType;

/**
 * Testes orientados a dados da sugestão de preço por canal de venda.
 *
 * <p>
 * Regras verificadas: o preço do canal preserva o mesmo lucro em reais do
 * preço base, as taxas percentuais do canal entram no denominador, as taxas
 * fixas entram como custo por venda e o valor recebido desconta as taxas do
 * canal. A margem percentual efetiva é medida depois de todas as taxas (da
 * empresa e do canal) e cai quando o canal cobra comissão.
 * </p>
 */
class ChannelPricingDDTTest {

	private static final BigDecimal PRODUCTION_COST = new BigDecimal("13.50");
	private static final BigDecimal SITE_COST = new BigDecimal("1.20");
	private static final BigDecimal MARGIN = new BigDecimal("0.50");
	private static final BigDecimal TAX = new BigDecimal("0.05");
	private static final BigDecimal PAYMENT_FEE = new BigDecimal("0.05");
	private static final BigDecimal LOSS = new BigDecimal("0.03");

	@ParameterizedTest
	@MethodSource("channelScenarios")
	@DisplayName("DDT: preço sugerido por canal aplica comissão e taxa fixa do canal")
	void suggestForChannel_ShouldMatchExpectedPrice(ChannelScenario scenario) {
		SalesChannel channel = new SalesChannel(scenario.channelId(), scenario.channelName(), true, null,
				scenario.fees(), null, null);

		ChannelPriceSuggestion suggestion = PricingCalculator.suggestForChannel(channel, PRODUCTION_COST, SITE_COST,
				MARGIN, TAX, PAYMENT_FEE, LOSS);

		assertEquals(0, scenario.expectedSuggestedPrice().compareTo(suggestion.suggestedPrice()),
				scenario.scenarioId() + " - preço esperado " + scenario.expectedSuggestedPrice() + " mas foi "
						+ suggestion.suggestedPrice());
		assertEquals(0, scenario.expectedNetRevenue().compareTo(suggestion.netRevenue()),
				scenario.scenarioId() + " - líquido esperado " + scenario.expectedNetRevenue() + " mas foi "
						+ suggestion.netRevenue());
		assertEquals(0, scenario.expectedEffectiveMargin().compareTo(suggestion.effectiveMarginPercent()),
				scenario.scenarioId() + " - margem efetiva esperada " + scenario.expectedEffectiveMargin()
						+ " mas foi " + suggestion.effectiveMarginPercent());
		assertEquals(0, scenario.expectedProfit().compareTo(suggestion.profit()),
				scenario.scenarioId() + " - lucro preservado esperado " + scenario.expectedProfit()
						+ " mas foi " + suggestion.profit());
	}

	@Test
	@DisplayName("Rejeita canal cujas taxas somam 100% ou mais com as taxas da empresa")
	void suggestForChannel_WhenDenominatorIsNotPositive_ShouldThrow() {
		SalesChannel channel = new SalesChannel(null, "Canal inválido", true, null,
				List.of(new SalesChannelFee(null, "Comissão", SalesChannelFeeType.PERCENT, new BigDecimal("0.90"),
						null)),
				null, null);

		assertThrows(IllegalArgumentException.class,
				() -> PricingCalculator.suggestForChannel(channel, PRODUCTION_COST, SITE_COST, MARGIN, TAX,
						PAYMENT_FEE, LOSS));
	}

	@Test
	@DisplayName("Canal sem taxas mantém o preço base da empresa")
	void suggestForChannel_WithoutFees_ShouldMatchBasePrice() {
		SalesChannel channel = new SalesChannel(null, "Site", true, null, List.of(), null, null);

		BigDecimal basePrice = PricingCalculator.summarize(List.of(PRODUCTION_COST), BigDecimal.ZERO,
				BigDecimal.ZERO, BigDecimal.ZERO, SITE_COST, MARGIN, TAX, PAYMENT_FEE, LOSS).suggestedPrice();
		ChannelPriceSuggestion suggestion = PricingCalculator.suggestForChannel(channel, PRODUCTION_COST, SITE_COST,
				MARGIN, TAX, PAYMENT_FEE, LOSS);

		assertEquals(0, basePrice.compareTo(suggestion.suggestedPrice()));
		assertEquals(0, BigDecimal.ZERO.compareTo(suggestion.percentFees()));
		assertEquals(0, BigDecimal.ZERO.compareTo(suggestion.fixedFees()));
	}

	static Stream<ChannelScenario> channelScenarios() {
		return Stream.of(
				new ChannelScenario("C01-COMISSAO-13", UUID.randomUUID(), "Mercado Livre",
						List.of(new SalesChannelFee(null, "Comissão", SalesChannelFeeType.PERCENT,
								new BigDecimal("0.13"), null)),
						new BigDecimal("46.71"), new BigDecimal("40.64"), new BigDecimal("0.4253"),
						new BigDecimal("19.86")),
				new ChannelScenario("C02-COMISSAO-20-FIXA", UUID.randomUUID(), "TikTok Shop",
						List.of(
								new SalesChannelFee(null, "Comissão", SalesChannelFeeType.PERCENT,
										new BigDecimal("0.20"), null),
								new SalesChannelFee(null, "Taxa fixa", SalesChannelFeeType.FIXED, null,
										new BigDecimal("1.50"))),
						new BigDecimal("53.83"), new BigDecimal("41.56"), new BigDecimal("0.3691"),
						new BigDecimal("19.86")),
				new ChannelScenario("C03-SEM-TAXAS", UUID.randomUUID(), "Revenda",
						List.of(),
						new BigDecimal("39.73"), new BigDecimal("39.73"), new BigDecimal("0.5000"),
						new BigDecimal("19.86")));
	}

	/**
	 * Cenário de sugestão de preço por canal.
	 *
	 * @param scenarioId             identificador do cenário
	 * @param channelId              identificador do canal
	 * @param channelName            nome do canal
	 * @param fees                   taxas cadastradas no canal
	 * @param expectedSuggestedPrice preço sugerido esperado
	 * @param expectedNetRevenue     valor recebido do canal esperado
	 * @param expectedEffectiveMargin margem líquida esperada em fração
	 * @param expectedProfit         lucro em reais preservado esperado
	 */
	record ChannelScenario(String scenarioId, UUID channelId, String channelName,
			List<SalesChannelFee> fees, BigDecimal expectedSuggestedPrice, BigDecimal expectedNetRevenue,
			BigDecimal expectedEffectiveMargin, BigDecimal expectedProfit) {
	}
}
