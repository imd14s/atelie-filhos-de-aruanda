package com.atelie.ecommerce.domain.finance.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.finance.model.StockItem;
import com.atelie.ecommerce.domain.finance.model.StockMovement;

/**
 * Porta de persistência para itens avulsos de estoque e suas movimentações.
 */
public interface StockItemGateway {

	/**
	 * Lista todos os itens avulsos ordenados por nome.
	 *
	 * @return lista de itens avulsos
	 */
	List<StockItem> findAllOrderByName();

	/**
	 * Busca um item avulso pelo identificador.
	 *
	 * @param stockItemId identificador do item
	 * @return item encontrado ou vazio
	 */
	Optional<StockItem> findById(UUID stockItemId);

	/**
	 * Busca um item avulso pelo nome ignorando caixa.
	 *
	 * @param name nome do item
	 * @return item encontrado ou vazio
	 */
	Optional<StockItem> findByNameIgnoreCase(String name);

	/**
	 * Salva ou atualiza um item avulso.
	 *
	 * @param stockItem modelo de domínio
	 * @return item persistido
	 */
	StockItem save(StockItem stockItem);

	/**
	 * Remove um item avulso pelo identificador.
	 *
	 * @param stockItemId identificador do item
	 */
	void deleteById(UUID stockItemId);

	/**
	 * Persiste uma movimentação de estoque avulso.
	 *
	 * @param movement movimentação a registrar
	 * @return movimentação persistida
	 */
	StockMovement saveMovement(StockMovement movement);

	/**
	 * Lista o histórico de movimentações de um item avulso do mais recente ao mais antigo.
	 *
	 * @param stockItemId identificador do item
	 * @return lista de movimentações
	 */
	List<StockMovement> findMovementsByItemId(UUID stockItemId);
}
