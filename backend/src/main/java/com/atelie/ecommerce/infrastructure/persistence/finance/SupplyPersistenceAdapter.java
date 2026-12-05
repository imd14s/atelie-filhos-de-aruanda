package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.SupplyGateway;
import com.atelie.ecommerce.domain.finance.model.Supply;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SupplyEntity;

/**
 * Adaptador JPA para persistência de insumos de produção.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupplyPersistenceAdapter implements SupplyGateway {

	private final JpaSupplyRepository repository;

	@Override
	public List<Supply> findAllOrderByName() {
		return repository.findAllByOrderByNameAsc().stream().map(this::toDomain).toList();
	}

	@Override
	public Optional<Supply> findById(UUID supplyId) {
		return repository.findById(supplyId).map(this::toDomain);
	}

	@Override
	public Optional<Supply> findByNameIgnoreCase(String name) {
		return repository.findByNameIgnoreCase(name).map(this::toDomain);
	}

	@Override
	@Transactional
	public Supply save(Supply supply) {
		SupplyEntity entity = supply.id() == null ? new SupplyEntity()
				: repository.findById(supply.id())
						.orElseThrow(() -> new NotFoundException("Insumo não encontrado."));
		entity.setName(supply.name().trim());
		entity.setPackageQuantity(supply.packageQuantity());
		entity.setUnit(supply.unit().trim());
		entity.setPackagePrice(supply.packagePrice());
		entity.setActive(supply.active());
		return toDomain(repository.save(entity));
	}

	@Override
	public boolean isUsedInAnyRecipe(UUID supplyId) {
		return repository.isUsedInAnyRecipe(supplyId);
	}

	@Override
	@Transactional
	public void deleteById(UUID supplyId) {
		repository.deleteById(supplyId);
	}

	/**
	 * Converte a entidade JPA de insumo para o modelo de domínio.
	 *
	 * @param entity entidade persistida
	 * @return modelo de domínio do insumo
	 */
	private Supply toDomain(SupplyEntity entity) {
		return new Supply(entity.getSupplyId(), entity.getName(), entity.getPackageQuantity(), entity.getUnit(),
				entity.getPackagePrice(), Boolean.TRUE.equals(entity.getActive()), entity.getCreatedAt(),
				entity.getUpdatedAt());
	}
}
