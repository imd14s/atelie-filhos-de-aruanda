package com.atelie.ecommerce.domain.finance.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.Supply;

/**
 * Porta de persistência para insumos de produção.
 */
public interface SupplyGateway {

	/**
	 * Lista todos os insumos ordenados por nome.
	 *
	 * @return lista de insumos
	 */
	List<Supply> findAllOrderByName();

	/**
	 * Busca um insumo pelo identificador.
	 *
	 * @param supplyId identificador do insumo
	 * @return insumo encontrado ou vazio
	 */
	Optional<Supply> findById(UUID supplyId);

	/**
	 * Busca um insumo pelo nome exato ignorando caixa.
	 *
	 * @param name nome do insumo
	 * @return insumo encontrado ou vazio
	 */
	Optional<Supply> findByNameIgnoreCase(String name);

	/**
	 * Salva ou atualiza um insumo.
	 *
	 * @param supply modelo de domínio
	 * @return insumo persistido
	 */
	Supply save(Supply supply);

	/**
	 * Verifica se o insumo está referenciado em alguma ficha de precificação.
	 *
	 * @param supplyId identificador do insumo
	 * @return verdadeiro se existir vínculo em ficha
	 */
	boolean isUsedInAnyRecipe(UUID supplyId);

	/**
	 * Remove um insumo pelo identificador.
	 *
	 * @param supplyId identificador do insumo
	 */
	void deleteById(UUID supplyId);
}
