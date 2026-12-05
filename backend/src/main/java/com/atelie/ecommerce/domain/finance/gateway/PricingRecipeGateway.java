package com.atelie.ecommerce.domain.finance.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.PricingRecipe;

/**
 * Porta de persistência para fichas técnicas de precificação.
 */
public interface PricingRecipeGateway {

	/**
	 * Lista todas as fichas ordenadas por nome.
	 *
	 * @return lista de fichas com seus itens carregados
	 */
	List<PricingRecipe> findAllOrderByName();

	/**
	 * Busca uma ficha pelo identificador.
	 *
	 * @param recipeId identificador da ficha
	 * @return ficha encontrada ou vazio
	 */
	Optional<PricingRecipe> findById(UUID recipeId);

	/**
	 * Salva ou atualiza uma ficha técnica com seus itens.
	 *
	 * @param recipe modelo da ficha técnica
	 * @return ficha persistida
	 */
	PricingRecipe save(PricingRecipe recipe);

	/**
	 * Remove uma ficha técnica pelo identificador.
	 *
	 * @param recipeId identificador da ficha
	 */
	void deleteById(UUID recipeId);
}
