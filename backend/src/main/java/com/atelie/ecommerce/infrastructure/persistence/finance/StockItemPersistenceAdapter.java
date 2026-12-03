package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.StockItemGateway;
import com.atelie.ecommerce.domain.finance.model.StockItem;
import com.atelie.ecommerce.domain.finance.model.StockMovement;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.StockItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.StockMovementEntity;

/**
 * Adaptador JPA para itens avulsos de estoque e histórico de movimentações.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockItemPersistenceAdapter implements StockItemGateway {

	private final JpaStockItemRepository itemRepository;
	private final JpaStockMovementRepository movementRepository;

	@Override
	public List<StockItem> findAllOrderByName() {
		return itemRepository.findAllByOrderByNameAsc().stream().map(this::toDomain).toList();
	}

	@Override
	public Optional<StockItem> findById(UUID stockItemId) {
		return itemRepository.findById(stockItemId).map(this::toDomain);
	}

	@Override
	public Optional<StockItem> findByNameIgnoreCase(String name) {
		return itemRepository.findByNameIgnoreCase(name).map(this::toDomain);
	}

	@Override
	@Transactional
	public StockItem save(StockItem stockItem) {
		StockItemEntity entity = stockItem.id() == null ? new StockItemEntity()
				: itemRepository.findById(stockItem.id())
						.orElseThrow(() -> new NotFoundException("Item de estoque não encontrado."));
		entity.setName(stockItem.name().trim());
		entity.setUnit(stockItem.unit().trim());
		entity.setQuantity(stockItem.quantity());
		entity.setMinimumQuantity(stockItem.minimumQuantity());
		return toDomain(itemRepository.save(entity));
	}

	@Override
	@Transactional
	public void deleteById(UUID stockItemId) {
		itemRepository.deleteById(stockItemId);
	}

	@Override
	@Transactional
	public StockMovement saveMovement(StockMovement movement) {
		StockItemEntity itemEntity = itemRepository.findById(movement.stockItemId())
				.orElseThrow(() -> new NotFoundException("Item de estoque não encontrado."));
		StockMovementEntity entity = new StockMovementEntity();
		entity.setStockItem(itemEntity);
		entity.setMovementType(movement.movementType());
		entity.setQuantity(movement.quantity());
		entity.setReason(movement.reason().trim());
		entity.setReferenceId(movement.referenceId());
		entity.setCreatedBy(movement.createdBy());
		return toMovementDomain(movementRepository.save(entity));
	}

	@Override
	public List<StockMovement> findMovementsByItemId(UUID stockItemId) {
		return movementRepository.findByStockItemStockItemIdOrderByCreatedAtDesc(stockItemId).stream()
				.map(this::toMovementDomain).toList();
	}

	/**
	 * Converte a entidade JPA de item avulso para o modelo de domínio.
	 *
	 * @param entity entidade persistida
	 * @return modelo de domínio
	 */
	private StockItem toDomain(StockItemEntity entity) {
		return new StockItem(entity.getStockItemId(), entity.getName(), entity.getUnit(), entity.getQuantity(),
				entity.getMinimumQuantity(), entity.getCreatedAt(), entity.getUpdatedAt());
	}

	/**
	 * Converte a entidade JPA de movimentação para o modelo de domínio.
	 *
	 * @param entity entidade persistida
	 * @return movimentação de domínio
	 */
	private StockMovement toMovementDomain(StockMovementEntity entity) {
		return new StockMovement(entity.getMovementId(), entity.getStockItem().getStockItemId(),
				entity.getMovementType(), entity.getQuantity(), entity.getReason(), entity.getReferenceId(),
				entity.getCreatedBy(), entity.getCreatedAt());
	}
}
