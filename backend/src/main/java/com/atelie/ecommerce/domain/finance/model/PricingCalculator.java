package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.atelie.ecommerce.domain.exception.InvalidPricingException;

/**
 * Calculadora pura de custos de insumos e preço sugerido de venda.
 *
 * <p>
 * Reproduz exatamente a fórmula da planilha de precificação: divide os custos
 * diretos totais (insumos + mão de obra + fixos + embalagem + site) por
 * {@code 1 - (margem + impostos + taxa de plataforma + perda)}, usando
 * precisão intermediária de 10 casas e arredondamento {@code HALF_UP} para
 * duas casas no preço sugerido final.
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
	 * Consolida custos diretos, taxas percentuais e preço sugerido de uma ficha.
	 *
	 * @param itemCosts          custos parciais de cada insumo usado
	 * @param laborCost          custo unitário de mão de obra
	 * @param fixedCost          rateio de custos fixos
	 * @param packagingCost      custo de embalagem
	 * @param siteCost           custo de operação do site
	 * @param marginPercent      margem desejada em fração (0 a 1)
	 * @param taxPercent         impostos em fração (0 a 1)
	 * @param platformFeePercent taxas de pagamento/plataforma em fração (0 a 1)
	 * @param lossPercent        perda e devolução em fração (0 a 1)
	 * @return resumo calculado com preço sugerido arredondado em duas casas
	 */
	public static PricingSummaryResult calculate(List<BigDecimal> itemCosts, BigDecimal laborCost,
			BigDecimal fixedCost, BigDecimal packagingCost, BigDecimal siteCost, BigDecimal marginPercent,
			BigDecimal taxPercent, BigDecimal platformFeePercent, BigDecimal lossPercent) {
		BigDecimal suppliesCost = BigDecimal.ZERO;
		if (itemCosts != null) {
			for (BigDecimal cost : itemCosts) {
				if (cost != null) {
					suppliesCost = suppliesCost.add(cost);
				}
			}
		}

		BigDecimal directCosts = suppliesCost
				.add(nonNegativeMoney(laborCost))
				.add(nonNegativeMoney(fixedCost))
				.add(nonNegativeMoney(packagingCost))
				.add(nonNegativeMoney(siteCost));

		BigDecimal variableRate = nonNegativeRate(marginPercent)
				.add(nonNegativeRate(taxPercent))
				.add(nonNegativeRate(platformFeePercent))
				.add(nonNegativeRate(lossPercent));

		BigDecimal denominator = BigDecimal.ONE.subtract(variableRate);
		if (denominator.compareTo(BigDecimal.ZERO) <= 0) {
			throw new InvalidPricingException(
					"A soma de margem, impostos, taxas e perdas deve ser menor que 100%.");
		}

		BigDecimal suggestedPrice = directCosts.divide(denominator, 2, RoundingMode.HALF_UP);
		return new PricingSummaryResult(
				suppliesCost.setScale(2, RoundingMode.HALF_UP),
				directCosts.setScale(2, RoundingMode.HALF_UP),
				variableRate.setScale(4, RoundingMode.HALF_UP),
				suggestedPrice);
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
	 * @param directCostsTotal  soma total de custos diretos em duas casas
	 * @param variableRateTotal soma das taxas percentuais em quatro casas
	 * @param suggestedPrice    preço de venda sugerido em duas casas
	 */
	public record PricingSummaryResult(BigDecimal suppliesCost, BigDecimal directCostsTotal,
			BigDecimal variableRateTotal, BigDecimal suggestedPrice) {
	}
}
