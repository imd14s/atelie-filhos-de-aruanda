package com.atelie.ecommerce.domain.finance.gateway;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.ProductCost;

/**
 * Persistência do histórico de custo das variantes do catálogo.
 */
public interface ProductCostGateway {

	/**
	 * Grava um novo registro de custo (nunca sobrescreve os anteriores).
	 *
	 * @param productCost custo a gravar
	 * @return custo gravado
	 */
	ProductCost save(ProductCost productCost);

	/**
	 * Custo vigente (último registro) de cada variante informada.
	 *
	 * @param variantIds variantes
	 * @return custos vigentes (variantes sem custo não aparecem)
	 */
	List<ProductCost> findCurrentByVariantIds(Collection<UUID> variantIds);

	/**
	 * Histórico completo das variantes informadas, do mais antigo ao mais novo.
	 *
	 * @param variantIds variantes
	 * @return registros de custo
	 */
	List<ProductCost> findHistoryByVariantIds(Collection<UUID> variantIds);

	/**
	 * Custos vigentes ligados a uma ficha de precificação.
	 *
	 * @param recipeId ficha
	 * @return custos vigentes cujo tipo é produção com esta ficha
	 */
	List<ProductCost> findCurrentByRecipeId(UUID recipeId);

	/**
	 * Quantidade de variantes cujo custo vigente usa cada ficha.
	 *
	 * @param recipeId ficha
	 * @return quantidade de variantes ligadas
	 */
	long countCurrentByRecipeId(UUID recipeId);

	/**
	 * Variantes ativas do catálogo que ainda não têm custo.
	 *
	 * @return identificadores das variantes sem custo
	 */
	List<UUID> findActiveVariantIdsWithoutCost();
}
