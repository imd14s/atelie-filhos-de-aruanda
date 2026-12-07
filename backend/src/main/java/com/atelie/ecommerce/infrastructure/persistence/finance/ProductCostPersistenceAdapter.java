package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.finance.gateway.ProductCostGateway;
import com.atelie.ecommerce.domain.finance.model.ProductCost;
import com.atelie.ecommerce.domain.finance.model.ProductCostType;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.ProductCostEntity;

/**
 * Adaptador JPA do histórico de custo das variantes.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductCostPersistenceAdapter implements ProductCostGateway {

	private final JpaProductCostRepository repository;

	/**
	 * Grava um novo registro de custo.
	 *
	 * @param productCost custo
	 * @return custo gravado
	 */
	@Override
	@Transactional
	public ProductCost save(ProductCost productCost) {
		ProductCostEntity entity = new ProductCostEntity();
		entity.setVariantId(productCost.variantId());
		entity.setCostType(productCost.costType().name());
		entity.setRecipeId(productCost.recipeId());
		entity.setPurchaseCost(productCost.purchaseCost());
		entity.setUnitCost(productCost.unitCost());
		entity.setValidFrom(productCost.validFrom());
		entity.setCreatedBy(productCost.createdBy());
		return toDomain(repository.save(entity));
	}

	/**
	 * Custo vigente das variantes.
	 *
	 * @param variantIds variantes
	 * @return custos vigentes
	 */
	@Override
	public List<ProductCost> findCurrentByVariantIds(Collection<UUID> variantIds) {
		if (variantIds == null || variantIds.isEmpty()) {
			return List.of();
		}
		return repository.findCurrentByVariantIds(variantIds).stream().map(this::toDomain).toList();
	}

	/**
	 * Histórico das variantes.
	 *
	 * @param variantIds variantes
	 * @return registros em ordem cronológica
	 */
	@Override
	public List<ProductCost> findHistoryByVariantIds(Collection<UUID> variantIds) {
		if (variantIds == null || variantIds.isEmpty()) {
			return List.of();
		}
		return repository.findByVariantIdInOrderByValidFromAscCreatedAtAsc(variantIds).stream().map(this::toDomain)
				.toList();
	}

	/**
	 * Custos vigentes ligados a uma ficha.
	 *
	 * @param recipeId ficha
	 * @return custos vigentes
	 */
	@Override
	public List<ProductCost> findCurrentByRecipeId(UUID recipeId) {
		return repository.findCurrentByRecipeId(recipeId).stream().map(this::toDomain).toList();
	}

	/**
	 * Quantidade de variantes ligadas à ficha.
	 *
	 * @param recipeId ficha
	 * @return quantidade
	 */
	@Override
	public long countCurrentByRecipeId(UUID recipeId) {
		return repository.findCurrentByRecipeId(recipeId).size();
	}

	/**
	 * Variantes ativas sem custo.
	 *
	 * @return identificadores
	 */
	@Override
	public List<UUID> findActiveVariantIdsWithoutCost() {
		return repository.findActiveVariantIdsWithoutCost();
	}

	/**
	 * Converte a entidade em modelo de domínio.
	 *
	 * @param entity entidade
	 * @return modelo
	 */
	private ProductCost toDomain(ProductCostEntity entity) {
		return new ProductCost(entity.getCostId(), entity.getVariantId(),
				ProductCostType.valueOf(entity.getCostType()), entity.getRecipeId(), null, entity.getPurchaseCost(),
				entity.getUnitCost(), entity.getValidFrom(), entity.getCreatedBy());
	}
}
