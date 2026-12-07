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
import com.atelie.ecommerce.domain.finance.model.ChannelPriceSuggestion;
import com.atelie.ecommerce.domain.finance.model.PricingCalculator;
import com.atelie.ecommerce.domain.finance.model.PricingRecipe;
import com.atelie.ecommerce.domain.finance.model.PricingRecipeItem;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;
import com.atelie.ecommerce.domain.finance.model.SalesChannel;
import com.atelie.ecommerce.domain.finance.model.Supply;

/**
 * Serviço de criação, edição e simulação de fichas de precificação.
 *
 * <p>
 * A ficha guarda apenas o custo de produção do produto. As taxas da empresa
 * (impostos, custo do site, taxa de pagamento e perda) vêm das configurações
 * de precificação e as taxas dos canais de venda são aplicadas na suggestão de
 * preço de cada canal.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class PricingService {

	private final PricingRecipeGateway recipeGateway;
	private final SupplyGateway supplyGateway;
	private final PricingSettingsService pricingSettingsService;
	private final SalesChannelService salesChannelService;
	private final AuditService auditService;
	private final ProductCostService productCostService;

	/**
	 * Lista todas as fichas de precificação cadastradas em ordem alfabética.
	 *
	 * @return lista de fichas com preço base e sugestões por canal
	 */
	@Transactional(readOnly = true)
	public List<PricingRecipeResponse> listAll() {
		PricingSettings settings = pricingSettingsService.currentSettings();
		List<SalesChannel> channels = salesChannelService.listActiveChannels();
		return recipeGateway.findAllOrderByName().stream()
				.map(recipe -> buildResponse(recipe, settings, channels))
				.toList();
	}

	/**
	 * Simula o preço sugerido sem gravar no banco de dados.
	 *
	 * @param request custos de produção, margem e insumos da ficha
	 * @return resultado detalhado da simulação
	 */
	@Transactional(readOnly = true)
	public PricingRecipeResponse simulate(PricingRecipeRequest request) {
		PricingSettings settings = pricingSettingsService.currentSettings();
		List<SalesChannel> channels = salesChannelService.listActiveChannels();
		PricingRecipe simulated = buildCalculatedModel(null, request);
		return buildResponse(simulated, settings, channels);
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
		PricingRecipeResponse response = buildResponse(saved, pricingSettingsService.currentSettings(),
				salesChannelService.listActiveChannels());
		auditService.log(AuditAction.CREATE, AuditResource.FINANCE, saved.id().toString(),
				"Ficha de precificação criada: " + saved.name() + " - R$ " + response.suggestedPrice(), principal);
		return response;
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
		productCostService.refreshRecipeCosts(saved, principal);
		PricingRecipeResponse response = buildResponse(saved, pricingSettingsService.currentSettings(),
				salesChannelService.listActiveChannels());
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, saved.id().toString(),
				"Ficha de precificação atualizada: " + saved.name() + " - R$ " + response.suggestedPrice(), principal);
		return response;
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
	 * Valida os insumos e monta o modelo de domínio da ficha.
	 *
	 * @param recipeId identificador existente ou nulo
	 * @param request  dados de entrada
	 * @return modelo de domínio com os insumos resolvidos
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
						unitCost.setScale(4, RoundingMode.HALF_UP), itemRequest.quantity(), itemCost));
			}
		}

		BigDecimal suppliesCost = BigDecimal.ZERO;
		for (BigDecimal itemCost : rawItemCosts) {
			suppliesCost = suppliesCost.add(itemCost);
		}

		return new PricingRecipe(recipeId, request.name().trim(), request.productVariantId(), request.marginPercent(),
				defaultZero(request.laborCost()), defaultZero(request.fixedCost()),
				defaultZero(request.packagingCost()), request.notes(), items,
				suppliesCost.setScale(2, RoundingMode.HALF_UP), null, null, List.of(), null, null);
	}

	/**
	 * Calcula o preço base e as sugestões por canal de uma ficha.
	 *
	 * @param recipe   ficha com os insumos resolvidos
	 * @param settings taxas fixas da empresa
	 * @param channels canais de venda ativos
	 * @return resposta calculada da ficha
	 */
	private PricingRecipeResponse buildResponse(PricingRecipe recipe, PricingSettings settings,
			List<SalesChannel> channels) {
		List<BigDecimal> itemCosts = recipe.items().stream()
				.map(PricingRecipeItem::totalCost)
				.toList();

		PricingCalculator.PricingSummaryResult summary = PricingCalculator.summarize(itemCosts, recipe.laborCost(),
				recipe.fixedCost(), recipe.packagingCost(), settings.siteCost(), recipe.marginPercent(),
				settings.taxPercent(), settings.paymentFeePercent(), settings.lossPercent());

		BigDecimal productionCost = PricingCalculator.calculateProductionCost(itemCosts, recipe.laborCost(),
				recipe.fixedCost(), recipe.packagingCost());

		List<ChannelPriceSuggestion> suggestions = new ArrayList<>();
		for (SalesChannel channel : channels) {
			suggestions.add(PricingCalculator.suggestForChannel(channel, productionCost, settings.siteCost(),
					recipe.marginPercent(), settings.taxPercent(), settings.paymentFeePercent(),
					settings.lossPercent()));
		}

		PricingRecipe priced = recipe.withPricing(summary.productionCostTotal(), summary.suggestedPrice(),
				suggestions);
		long linkedProducts = recipe.id() == null ? 0 : productCostService.countLinkedProducts(recipe.id());
		return PricingRecipeResponse.from(priced, settings, summary.variableRateTotal(), summary.profit(),
				linkedProducts);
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
