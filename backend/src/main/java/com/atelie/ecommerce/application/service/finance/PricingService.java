package com.atelie.ecommerce.application.service.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.finance.PricingRecipeItemRequest;
import com.atelie.ecommerce.application.dto.finance.PricingRecipeRequest;
import com.atelie.ecommerce.application.dto.finance.PricingRecipeResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.PricingRecipeGateway;
import com.atelie.ecommerce.domain.finance.gateway.SupplyGateway;
import com.atelie.ecommerce.domain.finance.model.PricingCalculator;
import com.atelie.ecommerce.domain.finance.model.PricingRecipe;
import com.atelie.ecommerce.domain.finance.model.PricingRecipeItem;
import com.atelie.ecommerce.domain.finance.model.Supply;

/**
 * Serviço de criação, edição e simulação de fichas de precificação.
 */
@Service
@RequiredArgsConstructor
public class PricingService {

	private final PricingRecipeGateway recipeGateway;
	private final SupplyGateway supplyGateway;
	private final AuditService auditService;

	/**
	 * Lista todas as fichas de precificação cadastradas em ordem alfabética.
	 *
	 * @return lista de fichas com preço sugerido calculado
	 */
	@Transactional(readOnly = true)
	public List<PricingRecipeResponse> listAll() {
		return recipeGateway.findAllOrderByName().stream().map(PricingRecipeResponse::from).toList();
	}

	/**
	 * Simula o preço sugerido sem gravar no banco de dados.
	 *
	 * @param request parâmetros de custos, margem, taxas e insumos
	 * @return resultado detalhado da simulação
	 */
	@Transactional(readOnly = true)
	public PricingRecipeResponse simulate(PricingRecipeRequest request) {
		PricingRecipe simulated = buildCalculatedModel(null, request);
		return PricingRecipeResponse.from(simulated);
	}

	/**
	 * Cria e grava uma nova ficha técnica de precificação.
	 *
	 * @param request   dados da ficha
	 * @param principal usuário autenticado
	 * @return ficha criada com preço sugerido
	 */
	@Transactional
	public PricingRecipeResponse create(PricingRecipeRequest request, UserPrincipal principal) {
		PricingRecipe model = buildCalculatedModel(null, request);
		PricingRecipe saved = recipeGateway.save(model);
		auditService.log(AuditAction.CREATE, AuditResource.FINANCE, saved.id().toString(),
				"Ficha de precificação criada: " + saved.name() + " - R$ " + saved.suggestedPrice(), principal);
		return PricingRecipeResponse.from(saved);
	}

	/**
	 * Atualiza uma ficha técnica existente.
	 *
	 * @param recipeId  identificador da ficha
	 * @param request   novos dados da ficha
	 * @param principal usuário autenticado
	 * @return ficha atualizada com preço sugerido recalculado
	 */
	@Transactional
	public PricingRecipeResponse update(UUID recipeId, PricingRecipeRequest request, UserPrincipal principal) {
		recipeGateway.findById(recipeId)
				.orElseThrow(() -> new NotFoundException("Ficha de precificação não encontrada."));
		PricingRecipe model = buildCalculatedModel(recipeId, request);
		PricingRecipe saved = recipeGateway.save(model);
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, saved.id().toString(),
				"Ficha de precificação atualizada: " + saved.name() + " - R$ " + saved.suggestedPrice(), principal);
		return PricingRecipeResponse.from(saved);
	}

	/**
	 * Exclui uma ficha técnica de precificação.
	 *
	 * @param recipeId  identificador da ficha
	 * @param principal usuário autenticado
	 */
	@Transactional
	public void delete(UUID recipeId, UserPrincipal principal) {
		PricingRecipe existing = recipeGateway.findById(recipeId)
				.orElseThrow(() -> new NotFoundException("Ficha de precificação não encontrada."));
		recipeGateway.deleteById(recipeId);
		auditService.log(AuditAction.DELETE, AuditResource.FINANCE, recipeId.toString(),
				"Ficha de precificação excluída: " + existing.name(), principal);
	}

	/**
	 * Valida os insumos e calcula todos os custos e preço sugerido da ficha.
	 *
	 * @param recipeId identificador existente ou nulo
	 * @param request  dados de entrada
	 * @return modelo de domínio calculado
	 */
	private PricingRecipe buildCalculatedModel(UUID recipeId, PricingRecipeRequest request) {
		List<PricingRecipeItem> items = new ArrayList<>();
		List<BigDecimal> rawItemCosts = new ArrayList<>();

		if (request.items() != null) {
			for (PricingRecipeItemRequest itemRequest : request.items()) {
				Supply supply = supplyGateway.findById(itemRequest.supplyId())
						.orElseThrow(() -> new NotFoundException("Insumo não encontrado."));
				BigDecimal unitCost = PricingCalculator.calculateSupplyUnitCost(supply.packagePrice(),
						supply.packageQuantity());
				BigDecimal itemCost = PricingCalculator.calculateItemCost(supply.packagePrice(),
						supply.packageQuantity(), itemRequest.quantity());
				rawItemCosts.add(itemCost);
				items.add(new PricingRecipeItem(null, supply.id(), supply.name(), supply.unit(),
						unitCost.setScale(4, RoundingMode.HALF_UP), itemRequest.quantity(),
						itemCost.setScale(2, RoundingMode.HALF_UP)));
			}
		}

		BigDecimal laborCost = defaultZero(request.laborCost());
		BigDecimal fixedCost = defaultZero(request.fixedCost());
		BigDecimal packagingCost = defaultZero(request.packagingCost());
		BigDecimal siteCost = defaultZero(request.siteCost());
		BigDecimal taxPercent = defaultZero(request.taxPercent());
		BigDecimal platformFeePercent = defaultZero(request.platformFeePercent());
		BigDecimal lossPercent = defaultZero(request.lossPercent());

		PricingCalculator.PricingSummaryResult calculated = PricingCalculator.calculate(rawItemCosts, laborCost,
				fixedCost, packagingCost, siteCost, request.marginPercent(), taxPercent, platformFeePercent,
				lossPercent);

		return new PricingRecipe(recipeId, request.name().trim(), request.productVariantId(), request.marginPercent(),
				laborCost, fixedCost, packagingCost, siteCost, taxPercent, platformFeePercent, lossPercent,
				request.notes(), items, calculated.suppliesCost(), calculated.directCostsTotal(),
				calculated.variableRateTotal(), calculated.suggestedPrice(), null, null);
	}

	/**
	 * Substitui valores nulos por zero para padronizar o cálculo.
	 *
	 * @param value valor de entrada ou nulo
	 * @return valor original ou {@code BigDecimal.ZERO}
	 */
	private BigDecimal defaultZero(BigDecimal value) {
		return value == null ? BigDecimal.ZERO : value;
	}
}
