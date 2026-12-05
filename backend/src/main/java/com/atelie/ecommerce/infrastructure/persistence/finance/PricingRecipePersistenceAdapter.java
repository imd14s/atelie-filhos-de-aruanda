package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.PricingRecipeGateway;
import com.atelie.ecommerce.domain.finance.model.PricingCalculator;
import com.atelie.ecommerce.domain.finance.model.PricingRecipe;
import com.atelie.ecommerce.domain.finance.model.PricingRecipeItem;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.PricingRecipeEntity;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.PricingRecipeItemEntity;
import com.atelie.ecommerce.infrastructure.persistence.finance.entity.SupplyEntity;

/**
 * Adaptador JPA para persistência de fichas de precificação e seus insumos vinculados.
 *
 * <p>
 * A ficha guarda apenas o custo de produção do produto. O preço é calculado na
 * camada de aplicação, que combina o custo de produção com as taxas da empresa
 * e as taxas dos canais de venda.
 * </p>
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PricingRecipePersistenceAdapter implements PricingRecipeGateway {

	private final JpaPricingRecipeRepository recipeRepository;
	private final JpaSupplyRepository supplyRepository;

	@Override
	public List<PricingRecipe> findAllOrderByName() {
		return recipeRepository.findAllByOrderByNameAsc().stream().map(this::toDomain).toList();
	}

	@Override
	public Optional<PricingRecipe> findById(UUID recipeId) {
		return recipeRepository.findById(recipeId).map(this::toDomain);
	}

	@Override
	@Transactional
	public PricingRecipe save(PricingRecipe recipe) {
		PricingRecipeEntity entity = recipe.id() == null ? new PricingRecipeEntity()
				: recipeRepository.findById(recipe.id())
						.orElseThrow(() -> new NotFoundException("Ficha de precificação não encontrada."));

		entity.setName(recipe.name().trim());
		entity.setProductVariantId(recipe.productVariantId());
		entity.setMarginPercent(recipe.marginPercent());
		entity.setLaborCost(recipe.laborCost());
		entity.setFixedCost(recipe.fixedCost());
		entity.setPackagingCost(recipe.packagingCost());
		entity.setNotes(recipe.notes());

		entity.getItems().clear();
		if (recipe.items() != null) {
			for (PricingRecipeItem itemModel : recipe.items()) {
				SupplyEntity supplyEntity = supplyRepository.findById(itemModel.supplyId())
						.orElseThrow(() -> new NotFoundException("Insumo não encontrado."));
				PricingRecipeItemEntity itemEntity = new PricingRecipeItemEntity();
				itemEntity.setRecipe(entity);
				itemEntity.setSupply(supplyEntity);
				itemEntity.setQuantity(itemModel.quantity());
				entity.getItems().add(itemEntity);
			}
		}

		return toDomain(recipeRepository.save(entity));
	}

	@Override
	@Transactional
	public void deleteById(UUID recipeId) {
		recipeRepository.deleteById(recipeId);
	}

	/**
	 * Converte uma ficha persistida para o modelo de domínio com os insumos resolvidos.
	 *
	 * @param entity entidade JPA carregada
	 * @return modelo de domínio da ficha
	 */
	private PricingRecipe toDomain(PricingRecipeEntity entity) {
		List<PricingRecipeItem> domainItems = new ArrayList<>();
		BigDecimal suppliesCost = BigDecimal.ZERO;

		for (PricingRecipeItemEntity itemEntity : entity.getItems()) {
			SupplyEntity supplyEntity = itemEntity.getSupply();
			BigDecimal unitCost = PricingCalculator.calculateSupplyUnitCost(supplyEntity.getPackagePrice(),
					supplyEntity.getPackageQuantity());
			BigDecimal itemCost = PricingCalculator.calculateItemCost(supplyEntity.getPackagePrice(),
					supplyEntity.getPackageQuantity(), itemEntity.getQuantity());
			suppliesCost = suppliesCost.add(itemCost);
			domainItems.add(new PricingRecipeItem(itemEntity.getItemId(), supplyEntity.getSupplyId(),
					supplyEntity.getName(), supplyEntity.getUnit(), unitCost.setScale(4, RoundingMode.HALF_UP),
					itemEntity.getQuantity(), itemCost));
		}

		return new PricingRecipe(entity.getRecipeId(), entity.getName(), entity.getProductVariantId(),
				entity.getMarginPercent(), entity.getLaborCost(), entity.getFixedCost(), entity.getPackagingCost(),
				entity.getNotes(), domainItems, suppliesCost.setScale(2, RoundingMode.HALF_UP), null, null,
				List.of(), entity.getCreatedAt(), entity.getUpdatedAt());
	}
}
