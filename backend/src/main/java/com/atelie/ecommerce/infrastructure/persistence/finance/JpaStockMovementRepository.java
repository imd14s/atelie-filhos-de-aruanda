package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.StockMovementEntity;

/**
 * Repositório Spring Data JPA para movimentações de itens avulsos.
 */
public interface JpaStockMovementRepository extends JpaRepository<StockMovementEntity, UUID> {

	/**
	 * Lista o histórico de movimentações de um item do mais recente ao mais antigo.
	 *
	 * @param stockItemId identificador do item avulso
	 * @return movimentações ordenadas por data decrescente
	 */
	List<StockMovementEntity> findByStockItemStockItemIdOrderByCreatedAtDesc(UUID stockItemId);
}
