package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.atelie.ecommerce.domain.exception.InvalidPricingException;

/**
 * Calculadora pura de custos de produção e preços de venda sugeridos.
 *
 * <p>
 * A precificação separa o que é custo do produto do que é taxa da empresa e
 * taxa do canal de venda. O custo de produção soma insumos, mão de obra, custo
 * fixo rateado e embalagem. O preço base soma o custo do site da empresa e
 * divide pelo que sobra da taxa variável (margem, impostos, taxa de pagamento
 * e perda).
 * </p>
 *
 * <p>
 * O preço base reproduz exatamente a fórmula da planilha de controle. O preço
 * de cada canal de venda preserva o <strong>mesmo lucro em reais</strong> do
 * preço base: o lucro desejado entra no numerador e o denominador desconta
 * apenas as taxas que realmente incidem sobre a venda (impostos, taxa de
 * pagamento, perda e percentuais do canal). Assim, vender em um canal com
 * comissão não aumenta nem reduz o lucro absoluto da empresa.
 * </p>
 */
public final class PricingCalculator {

	private static final int INTERMEDIATE_SCALE = 10;

	private PricingCalculator() {
	}

	/**
	 * Calcula o custo unitário de um insumo dividindo o valor da embalagem pela quantidade.
	 *
	 * @param packagePrice    preço pago na embalagem
	 * @param packageQuantity quantidade contida na embalagem
	 * @return custo unitário com precisão intermediária de dez casas
	 */
	public static BigDecimal calculateSupplyUnitCost(BigDecimal packagePrice, BigDecimal packageQuantity) {
		if (packageQuantity == null || packageQuantity.compareTo(BigDecimal.ZERO) <= 0) {
			throw new InvalidPricingException("A quantidade da embalagem deve ser maior que zero.");
		}
		BigDecimal safePrice = nonNegativeMoney(packagePrice);
		return safePrice.divide(packageQuantity, INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
	}

	/**
	 * Calcula o custo de um item de insumo na ficha técnica.
	 *
	 * @param packagePrice    preço da embalagem do insumo
	 * @param packageQuantity quantidade contida na embalagem
	 * @param usedQuantity    quantidade usada na ficha
	 * @return custo parcial do insumo na ficha com precisão intermediária
	 */
	public static BigDecimal calculateItemCost(BigDecimal packagePrice, BigDecimal packageQuantity,
			BigDecimal usedQuantity) {
		if (usedQuantity == null || usedQuantity.compareTo(BigDecimal.ZERO) <= 0) {
			throw new InvalidPricingException("A quantidade usada do insumo deve ser maior que zero.");
		}
		BigDecimal unitCost = calculateSupplyUnitCost(packagePrice, packageQuantity);
		return unitCost.multiply(usedQuantity).setScale(INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
	}

	/**
	 * Calcula o custo de produção da ficha (insumos, mão de obra, custo fixo e embalagem).
	 *
	 * @param itemCosts     custos parciais de cada insumo usado
	 * @param laborCost     custo unitário de mão de obra
	 * @param fixedCost     rateio de custos fixos (aluguel, energia, internet)
	 * @param packagingCost custo de embalagem por unidade
	 * @return custo de produção com precisão intermediária de dez casas
	 */
	public static BigDecimal calculateProductionCost(List<BigDecimal> itemCosts, BigDecimal laborCost,
			BigDecimal fixedCost, BigDecimal packagingCost) {
		BigDecimal suppliesCost = BigDecimal.ZERO;
		if (itemCosts != null) {
			for (BigDecimal cost : itemCosts) {
				if (cost != null) {
					suppliesCost = suppliesCost.add(cost);
				}
			}
		}

		return suppliesCost
				.add(nonNegativeMoney(laborCost))
				.add(nonNegativeMoney(fixedCost))
				.add(nonNegativeMoney(packagingCost))
				.setScale(INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
	}

	/**
	 * Consolida custo de produção, taxas da empresa e preço base sugerido de uma ficha.
	 *
	 * @param itemCosts          custos parciais de cada insumo usado
	 * @param laborCost          custo unitário de mão de obra
	 * @param fixedCost          rateio de custos fixos
	 * @param packagingCost      custo de embalagem
	 * @param siteCost           custo fixo do site cobrado por venda
	 * @param marginPercent      margem desejada em fração (0 a 1)
	 * @param taxPercent         impostos em fração (0 a 1)
	 * @param paymentFeePercent  taxa de pagamento em fração (0 a 1)
	 * @param lossPercent        perda e devolução em fração (0 a 1)
	 * @return resumo calculado com preço base e lucro desejado em reais
	 */
	public static PricingSummaryResult summarize(List<BigDecimal> itemCosts, BigDecimal laborCost,
			BigDecimal fixedCost, BigDecimal packagingCost, BigDecimal siteCost, BigDecimal marginPercent,
			BigDecimal taxPercent, BigDecimal paymentFeePercent, BigDecimal lossPercent) {
		BigDecimal suppliesCost = BigDecimal.ZERO;
		if (itemCosts != null) {
			for (BigDecimal cost : itemCosts) {
				if (cost != null) {
					suppliesCost = suppliesCost.add(cost);
				}
			}
		}

		BigDecimal productionCost = calculateProductionCost(itemCosts, laborCost, fixedCost, packagingCost);
		BigDecimal variableRate = companyVariableRate(marginPercent, taxPercent, paymentFeePercent, lossPercent);
		BigDecimal suggestedPrice = calculatePrice(productionCost, siteCost, variableRate, BigDecimal.ZERO);
		BigDecimal exactBasePrice = calculateExactPrice(productionCost, siteCost, variableRate,
				BigDecimal.ZERO);
		BigDecimal profit = calculateProfit(exactBasePrice, marginPercent);

		return new PricingSummaryResult(
				suppliesCost.setScale(2, RoundingMode.HALF_UP),
				productionCost.setScale(2, RoundingMode.HALF_UP),
				variableRate.setScale(4, RoundingMode.HALF_UP),
				suggestedPrice,
				profit);
	}

	/**
	 * Calcula a sugestão de preço de venda para um canal de venda preservando o
	 * mesmo lucro em reais do preço base do site.
	 *
	 * <p>
	 * O lucro desejado (preço base exato × margem) entra no numerador. O
	 * denominador desconta apenas os percentuais que incidem sobre a venda:
	 * impostos, taxa de pagamento, perda e os percentuais do canal. A margem não
	 * entra no denominador, porque ela já está representada pelo lucro em reais
	 * somado ao custo. Por isso um canal sem taxas devolve exatamente o preço
	 * base.
	 * </p>
	 *
	 * <p>
	 * O valor recebido desconta as taxas do próprio canal. A margem efetiva
	 * desconta, além disso, as taxas da empresa e o custo de produção com o custo
	 * do site, medindo a margem percentual que sobra em cada canal — que é menor
	 * que a margem da ficha porque o preço cresceu para absorver a comissão.
	 * </p>
	 *
	 * @param channel           canal com as taxas cadastradas
	 * @param productionCost    custo de produção da ficha
	 * @param siteCost          custo fixo do site cobrado por venda
	 * @param marginPercent     margem desejada em fração (0 a 1)
	 * @param taxPercent        impostos em fração (0 a 1)
	 * @param paymentFeePercent taxa de pagamento em fração (0 a 1)
	 * @param lossPercent       perda e devolução em fração (0 a 1)
	 * @return sugestão de preço com lucro preservado, valor líquido e margem efetiva
	 */
	public static ChannelPriceSuggestion suggestForChannel(SalesChannel channel, BigDecimal productionCost,
			BigDecimal siteCost, BigDecimal marginPercent, BigDecimal taxPercent, BigDecimal paymentFeePercent,
			BigDecimal lossPercent) {
		BigDecimal percentFees = channel.totalPercentFees();
		BigDecimal fixedFees = channel.totalFixedFees();
		BigDecimal companyRate = companyVariableRate(marginPercent, taxPercent, paymentFeePercent, lossPercent);
		BigDecimal companyFees = companyFeesRate(taxPercent, paymentFeePercent, lossPercent);

		BigDecimal exactBasePrice = calculateExactPrice(productionCost, siteCost, companyRate, BigDecimal.ZERO);
		BigDecimal exactProfit = exactBasePrice.multiply(nonNegativeRate(marginPercent));
		BigDecimal preservedProfit = calculateProfit(exactBasePrice, marginPercent);

		BigDecimal variableRate = companyFees.add(percentFees);
		BigDecimal suggestedPrice = calculateChannelPrice(productionCost, siteCost, fixedFees, exactProfit,
				variableRate);

		BigDecimal netRevenue = suggestedPrice.multiply(BigDecimal.ONE.subtract(percentFees))
				.subtract(fixedFees)
				.setScale(2, RoundingMode.HALF_UP);

		BigDecimal netAfterCompanyFees = suggestedPrice.multiply(BigDecimal.ONE.subtract(percentFees))
				.subtract(companyFees.multiply(suggestedPrice))
				.subtract(fixedFees);

		BigDecimal effectiveMargin = BigDecimal.ZERO;
		if (suggestedPrice.compareTo(BigDecimal.ZERO) > 0) {
			effectiveMargin = netAfterCompanyFees
					.subtract(nonNegativeMoney(productionCost))
					.subtract(nonNegativeMoney(siteCost))
					.divide(suggestedPrice, 4, RoundingMode.HALF_UP);
		}

		return new ChannelPriceSuggestion(channel.id(), channel.name(),
				percentFees.setScale(4, RoundingMode.HALF_UP), fixedFees.setScale(2, RoundingMode.HALF_UP),
				suggestedPrice, netRevenue, effectiveMargin, preservedProfit);
	}

	/**
	 * Soma as taxas percentuais da empresa aplicadas a todas as fichas.
	 *
	 * @param marginPercent     margem desejada em fração (0 a 1)
	 * @param taxPercent        impostos em fração (0 a 1)
	 * @param paymentFeePercent taxa de pagamento em fração (0 a 1)
	 * @param lossPercent       perda e devolução em fração (0 a 1)
	 * @return taxa variável da empresa com precisão intermediária
	 */
	private static BigDecimal companyVariableRate(BigDecimal marginPercent, BigDecimal taxPercent,
			BigDecimal paymentFeePercent, BigDecimal lossPercent) {
		return nonNegativeRate(marginPercent)
				.add(companyFeesRate(taxPercent, paymentFeePercent, lossPercent));
	}

	/**
	 * Soma as taxas percentuais da empresa que incidem sobre a venda, sem a margem.
	 *
	 * <p>
	 * No cálculo do canal o lucro desejado já está no numerador, então a margem não
	 * pode ser descontada novamente no denominador.
	 * </p>
	 *
	 * @param taxPercent        impostos em fração (0 a 1)
	 * @param paymentFeePercent taxa de pagamento em fração (0 a 1)
	 * @param lossPercent       perda e devolução em fração (0 a 1)
	 * @return soma das taxas da empresa sem a margem
	 */
	private static BigDecimal companyFeesRate(BigDecimal taxPercent, BigDecimal paymentFeePercent,
			BigDecimal lossPercent) {
		return nonNegativeRate(taxPercent)
				.add(nonNegativeRate(paymentFeePercent))
				.add(nonNegativeRate(lossPercent));
	}

	/**
	 * Divide o custo total pelo que sobra da taxa variável.
	 *
	 * @param productionCost  custo de produção da ficha
	 * @param siteCost        custo fixo do site
	 * @param variableRate    taxa variável total (empresa e canal)
	 * @param extraFixedCost  taxas fixas adicionais (canal de venda)
	 * @return preço sugerido arredondado em duas casas
	 */
	private static BigDecimal calculatePrice(BigDecimal productionCost, BigDecimal siteCost,
			BigDecimal variableRate, BigDecimal extraFixedCost) {
		BigDecimal denominator = requirePositiveDenominator(variableRate);
		BigDecimal totalCost = nonNegativeMoney(productionCost)
				.add(nonNegativeMoney(siteCost))
				.add(nonNegativeMoney(extraFixedCost));
		return totalCost.divide(denominator, 2, RoundingMode.HALF_UP);
	}

	/**
	 * Calcula o preço exato (sem arredondar em centavos) para servir de base ao
	 * lucro que será preservado nos canais.
	 *
	 * @param productionCost custo de produção da ficha
	 * @param siteCost       custo fixo do site
	 * @param variableRate   taxa variável da empresa
	 * @param extraFixedCost taxas fixas adicionais
	 * @return preço com precisão intermediária de dez casas
	 */
	private static BigDecimal calculateExactPrice(BigDecimal productionCost, BigDecimal siteCost,
			BigDecimal variableRate, BigDecimal extraFixedCost) {
		BigDecimal denominator = requirePositiveDenominator(variableRate);
		BigDecimal totalCost = nonNegativeMoney(productionCost)
				.add(nonNegativeMoney(siteCost))
				.add(nonNegativeMoney(extraFixedCost));
		return totalCost.divide(denominator, INTERMEDIATE_SCALE, RoundingMode.HALF_UP);
	}

	/**
	 * Calcula o lucro desejado em reais a partir do preço base exato.
	 *
	 * @param exactBasePrice preço base sem arredondamento
	 * @param marginPercent  margem desejada em fração (0 a 1)
	 * @return lucro em reais arredondado em duas casas
	 */
	private static BigDecimal calculateProfit(BigDecimal exactBasePrice, BigDecimal marginPercent) {
		return exactBasePrice.multiply(nonNegativeRate(marginPercent)).setScale(2, RoundingMode.HALF_UP);
	}

	/**
	 * Calcula o preço de um canal somando o lucro desejado ao custo por venda.
	 *
	 * @param productionCost     custo de produção da ficha
	 * @param siteCost           custo fixo do site
	 * @param channelFixedFees   taxas fixas do canal
	 * @param desiredProfit      lucro em reais que deve ser preservado
	 * @param variableRate       taxas percentuais que incidem sobre a venda
	 * @return preço do canal arredondado em duas casas
	 */
	private static BigDecimal calculateChannelPrice(BigDecimal productionCost, BigDecimal siteCost,
			BigDecimal channelFixedFees, BigDecimal desiredProfit, BigDecimal variableRate) {
		BigDecimal denominator = requirePositiveDenominator(variableRate);
		BigDecimal totalCost = nonNegativeMoney(productionCost)
				.add(nonNegativeMoney(siteCost))
				.add(nonNegativeMoney(channelFixedFees))
				.add(nonNegativeMoney(desiredProfit));
		return totalCost.divide(denominator, 2, RoundingMode.HALF_UP);
	}

	/**
	 * Garante que a taxa variável deixa um denominador positivo.
	 *
	 * @param variableRate soma das taxas que incidem sobre a venda
	 * @return denominador {@code 1 − variableRate}
	 */
	private static BigDecimal requirePositiveDenominator(BigDecimal variableRate) {
		BigDecimal denominator = BigDecimal.ONE.subtract(variableRate);
		if (denominator.compareTo(BigDecimal.ZERO) <= 0) {
			throw new InvalidPricingException(
					"A soma de margem, impostos, taxas e perdas deve ser menor que 100%.");
		}
		return denominator;
	}

	/**
	 * Garante valor monetário não nulo e não negativo.
	 *
	 * @param value valor de entrada
	 * @return valor sanitizado ou zero
	 */
	private static BigDecimal nonNegativeMoney(BigDecimal value) {
		if (value == null) {
			return BigDecimal.ZERO;
		}
		if (value.compareTo(BigDecimal.ZERO) < 0) {
			throw new InvalidPricingException("Custos não podem ser negativos.");
		}
		return value;
	}

	/**
	 * Garante taxa percentual em fração não nula entre 0 e 1.
	 *
	 * @param value taxa em fração
	 * @return taxa sanitizada ou zero
	 */
	private static BigDecimal nonNegativeRate(BigDecimal value) {
		if (value == null) {
			return BigDecimal.ZERO;
		}
		if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.ONE) > 0) {
			throw new InvalidPricingException("Taxas percentuais devem estar entre 0% e 100%.");
		}
		return value;
	}

	/**
	 * Resultado consolidado do cálculo de precificação.
	 *
	 * @param suppliesCost      soma dos custos de insumos em duas casas
	 * @param productionCostTotal custo total de produção em duas casas
	 * @param variableRateTotal soma das taxas da empresa em quatro casas
	 * @param suggestedPrice    preço de venda base sugerido em duas casas
	 * @param profit            lucro desejado em reais preservado nos canais
	 */
	public record PricingSummaryResult(BigDecimal suppliesCost, BigDecimal productionCostTotal,
			BigDecimal variableRateTotal, BigDecimal suggestedPrice, BigDecimal profit) {
	}
}
