package com.atelie.ecommerce.domain.finance.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Histórico de custos das variantes, para descobrir o custo vigente numa data
 * (ex.: data de um pedido do site). Mudar o custo hoje não altera o lucro de
 * vendas passadas.
 */
public final class ProductCostHistory {

	private final Map<UUID, List<ProductCost>> costsByVariant = new HashMap<>();

	/**
	 * Monta o histórico a partir dos registros de custo.
	 *
	 * @param costs registros (qualquer ordem)
	 */
	public ProductCostHistory(Collection<ProductCost> costs) {
		if (costs != null) {
			for (ProductCost cost : costs) {
				if (cost != null && cost.variantId() != null && cost.validFrom() != null) {
					costsByVariant.computeIfAbsent(cost.variantId(), variantKey -> new ArrayList<>()).add(cost);
				}
			}
		}
		costsByVariant.values().forEach(list -> list.sort(Comparator.comparing(ProductCost::validFrom)));
	}

	/**
	 * Custo unitário vigente da variante no instante informado. Vendas anteriores
	 * ao primeiro custo cadastrado usam esse primeiro custo (melhor informação
	 * disponível); depois disso, vale o último custo até a data.
	 *
	 * @param variantId variante
	 * @param moment    instante (ex.: criação do pedido)
	 * @return custo unitário, ou nulo quando a variante não tem custo cadastrado
	 */
	public BigDecimal unitCostAt(UUID variantId, OffsetDateTime moment) {
		List<ProductCost> history = costsByVariant.get(variantId);
		if (history == null || history.isEmpty() || moment == null) {
			return null;
		}
		BigDecimal found = history.get(0).unitCost();
		for (ProductCost cost : history) {
			if (cost.validFrom().isAfter(moment)) {
				break;
			}
			found = cost.unitCost();
		}
		return found;
	}
}
