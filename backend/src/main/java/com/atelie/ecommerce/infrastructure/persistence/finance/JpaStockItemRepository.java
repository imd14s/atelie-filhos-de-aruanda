package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.StockItemEntity;

/**
 * Repositório Spring Data JPA para itens avulsos de estoque.
 */
public interface JpaStockItemRepository extends JpaRepository<StockItemEntity, UUID> {

	/**
	 * Lista todos os itens avulsos ordenados alfabeticamente.
	 *
	 * @return lista de itens avulsos
	 */
	List<StockItemEntity> findAllByOrderByNameAsc();

	/**
	 * Busca um item avulso pelo nome ignorando maiúsculas e minúsculas.
	 *
	 * @param name nome do item
	 * @return item encontrado ou vazio
	 */
	Optional<StockItemEntity> findByNameIgnoreCase(String name);
}
