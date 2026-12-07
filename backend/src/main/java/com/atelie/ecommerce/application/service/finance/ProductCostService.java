package com.atelie.ecommerce.application.service.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.finance.ProductCostRequest;
import com.atelie.ecommerce.application.dto.finance.ProductCostResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.PricingRecipeGateway;
import com.atelie.ecommerce.domain.finance.gateway.ProductCostGateway;
import com.atelie.ecommerce.domain.finance.model.PricingCalculator;
import com.atelie.ecommerce.domain.finance.model.PricingRecipe;
import com.atelie.ecommerce.domain.finance.model.PricingRecipeItem;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;
import com.atelie.ecommerce.domain.finance.model.ProductCost;
import com.atelie.ecommerce.domain.finance.model.ProductCostHistory;
import com.atelie.ecommerce.domain.finance.model.ProductCostType;
import com.atelie.ecommerce.domain.finance.model.SaleProfitCalculator;

/**
 * Custo dos produtos do catálogo para o Financeiro: produção (ficha de
 * precificação) ou compra para revenda. Toda mudança grava um novo registro
 * (histórico), e o preço do produto nunca é alterado.
 */
@Service
@RequiredArgsConstructor
public class ProductCostService {

	private final ProductCostGateway costGateway;
	private final PricingRecipeGateway recipeGateway;
	private final ProductVariantGateway variantGateway;
	private final PricingSettingsService pricingSettingsService;
	private final AuditService auditService;

	/**
	 * Custo vigente e lucro no preço atual das variantes informadas.
	 *
	 * @param variantIds variantes (ex.: página do catálogo exibida no painel)
	 * @return uma linha por variante encontrada, com ou sem custo
	 */
	@Transactional(readOnly = true)
	public List<ProductCostResponse> listByVariants(List<UUID> variantIds) {
		if (variantIds == null || variantIds.isEmpty()) {
			return List.of();
		}
		List<ProductVariant> variants = variantGateway.findAllByIds(variantIds);
		return buildResponses(variants);
	}

	/**
	 * Variantes ativas que ainda não têm custo (filtro "sem custo").
	 *
	 * @return variantes sem custo
	 */
	@Transactional(readOnly = true)
	public List<ProductCostResponse> listWithoutCost() {
		List<UUID> missing = costGateway.findActiveVariantIdsWithoutCost();
		if (missing.isEmpty()) {
			return List.of();
		}
		return buildResponses(variantGateway.findAllByIds(missing));
	}

	/**
	 * Histórico de custos da variante, do mais antigo ao mais novo.
	 *
	 * @param variantId variante
	 * @return registros de custo
	 */
	@Transactional(readOnly = true)
	public List<ProductCost> history(UUID variantId) {
		return costGateway.findHistoryByVariantIds(List.of(variantId)).stream().map(this::withRecipeName).toList();
	}

	/**
	 * Custo unitário vigente de uma variante (usado para sugerir o custo na venda
	 * manual).
	 *
	 * @param variantId variante (pode ser nula)
	 * @return custo ou nulo quando não cadastrado
	 */
	@Transactional(readOnly = true)
	public BigDecimal currentUnitCost(UUID variantId) {
		if (variantId == null) {
			return null;
		}
		return costGateway.findCurrentByVariantIds(List.of(variantId)).stream().findFirst()
				.map(ProductCost::unitCost).orElse(null);
	}

	/**
	 * Histórico das variantes, para achar o custo vigente na data de cada pedido.
	 *
	 * @param variantIds variantes
	 * @return histórico consultável por data
	 */
	@Transactional(readOnly = true)
	public ProductCostHistory historyFor(Collection<UUID> variantIds) {
		return new ProductCostHistory(costGateway.findHistoryByVariantIds(variantIds));
	}

	/**
	 * Define o custo vigente de uma variante (novo registro no histórico).
	 *
	 * @param variantId variante
	 * @param request   tipo, ficha ou custo de compra
	 * @param principal usuário autenticado
	 * @return variante com custo e lucro no preço atual
	 */
	@Transactional
	public ProductCostResponse save(UUID variantId, ProductCostRequest request, UserPrincipal principal) {
		ProductVariant variant = variantGateway.findById(variantId)
				.orElseThrow(() -> new NotFoundException("Produto não encontrado."));
		if (request == null || request.costType() == null) {
			throw new BusinessException("Informe se o produto é de produção ou de revenda.");
		}
		ProductCost cost = request.costType() == ProductCostType.PRODUCTION
				? productionCost(variantId, request.recipeId(), principal)
				: resaleCost(variantId, request.purchaseCost(), principal);
		ProductCost saved = costGateway.save(cost);
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, variantId.toString(),
				"Custo do produto definido: " + variant.getTitle() + " - R$ " + saved.unitCost(), principal);
		return toResponse(variant, withRecipeName(saved), pricingSettingsService.currentSettings());
	}

	/**
	 * Após salvar uma ficha, grava novo custo para as variantes ligadas a ela
	 * cujo valor mudou (vendas passadas mantêm o custo antigo).
	 *
	 * @param recipe    ficha salva
	 * @param principal usuário autenticado
	 */
	@Transactional
	public void refreshRecipeCosts(PricingRecipe recipe, UserPrincipal principal) {
		if (recipe == null || recipe.id() == null) {
			return;
		}
		BigDecimal newCost = recipeUnitCost(recipe);
		for (ProductCost current : costGateway.findCurrentByRecipeId(recipe.id())) {
			if (current.unitCost() != null && current.unitCost().compareTo(newCost) == 0) {
				continue;
			}
			costGateway.save(new ProductCost(null, current.variantId(), ProductCostType.PRODUCTION, recipe.id(), null,
					null, newCost, OffsetDateTime.now(), actor(principal)));
			auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, current.variantId().toString(),
					"Custo do produto recalculado pela ficha " + recipe.name() + ": R$ " + newCost, principal);
		}
	}

	/**
	 * Quantidade de produtos que usam a ficha como custo.
	 *
	 * @param recipeId ficha
	 * @return quantidade de variantes ligadas
	 */
	@Transactional(readOnly = true)
	public long countLinkedProducts(UUID recipeId) {
		return costGateway.countCurrentByRecipeId(recipeId);
	}

	/**
	 * Custo unitário de produção de uma ficha (insumos + mão de obra + custo fixo
	 * + embalagem), em centavos.
	 *
	 * @param recipe ficha
	 * @return custo unitário
	 */
	public static BigDecimal recipeUnitCost(PricingRecipe recipe) {
		List<BigDecimal> itemCosts = recipe.items() == null ? List.of()
				: recipe.items().stream().map(PricingRecipeItem::totalCost).toList();
		return PricingCalculator.calculateProductionCost(itemCosts, recipe.laborCost(), recipe.fixedCost(),
				recipe.packagingCost()).setScale(2, RoundingMode.HALF_UP);
	}

	/**
	 * Monta o custo de produção a partir da ficha.
	 *
	 * @param variantId variante
	 * @param recipeId  ficha
	 * @param principal autor
	 * @return custo a gravar
	 */
	private ProductCost productionCost(UUID variantId, UUID recipeId, UserPrincipal principal) {
		if (recipeId == null) {
			throw new BusinessException("Escolha a ficha de precificação do produto.");
		}
		PricingRecipe recipe = recipeGateway.findById(recipeId)
				.orElseThrow(() -> new NotFoundException("Ficha de precificação não encontrada."));
		return new ProductCost(null, variantId, ProductCostType.PRODUCTION, recipe.id(), recipe.name(), null,
				recipeUnitCost(recipe), OffsetDateTime.now(), actor(principal));
	}

	/**
	 * Monta o custo de revenda a partir do custo de compra.
	 *
	 * @param variantId    variante
	 * @param purchaseCost custo de compra por unidade
	 * @param principal    autor
	 * @return custo a gravar
	 */
	private ProductCost resaleCost(UUID variantId, BigDecimal purchaseCost, UserPrincipal principal) {
		if (purchaseCost == null || purchaseCost.signum() < 0) {
			throw new BusinessException("Informe o custo de compra do produto (zero ou mais).");
		}
		BigDecimal unitCost = purchaseCost.setScale(2, RoundingMode.HALF_UP);
		return new ProductCost(null, variantId, ProductCostType.RESALE, null, null, unitCost, unitCost,
				OffsetDateTime.now(), actor(principal));
	}

	/**
	 * Monta as linhas de resposta com o custo vigente de cada variante.
	 *
	 * @param variants variantes do catálogo
	 * @return respostas
	 */
	private List<ProductCostResponse> buildResponses(List<ProductVariant> variants) {
		List<UUID> variantIds = variants.stream().map(ProductVariant::getId).filter(Objects::nonNull).toList();
		Map<UUID, ProductCost> costByVariant = new HashMap<>();
		for (ProductCost cost : costGateway.findCurrentByVariantIds(variantIds)) {
			costByVariant.put(cost.variantId(), cost);
		}
		Map<UUID, String> recipeNames = new HashMap<>();
		PricingSettings settings = pricingSettingsService.currentSettings();
		List<ProductCostResponse> responses = new ArrayList<>();
		for (ProductVariant variant : variants) {
			ProductCost cost = costByVariant.get(variant.getId());
			if (cost != null && cost.recipeId() != null) {
				String name = recipeNames.computeIfAbsent(cost.recipeId(),
						recipeKey -> recipeGateway.findById(recipeKey).map(PricingRecipe::name).orElse(null));
				cost = new ProductCost(cost.id(), cost.variantId(), cost.costType(), cost.recipeId(), name,
						cost.purchaseCost(), cost.unitCost(), cost.validFrom(), cost.createdBy());
			}
			responses.add(toResponse(variant, cost, settings));
		}
		return responses;
	}

	/**
	 * Converte variante + custo em resposta, com o lucro de uma venda no site.
	 *
	 * @param variant  variante
	 * @param cost     custo vigente (nulo = sem custo)
	 * @param settings taxas da empresa
	 * @return resposta
	 */
	private ProductCostResponse toResponse(ProductVariant variant, ProductCost cost, PricingSettings settings) {
		BigDecimal price = variant.getPrice();
		BigDecimal unitProfit = null;
		BigDecimal margin = null;
		if (cost != null && price != null) {
			SaleProfitCalculator.ProfitResult result = SaleProfitCalculator.calculate(price, 1, cost.unitCost(),
					siteRates(settings));
			unitProfit = result.profit();
			margin = result.realizedMargin();
		}
		return new ProductCostResponse(variant.getId(), variant.getTitle(), variant.getSku(),
				variantLabel(variant), variant.getImageUrl(), price, cost == null ? null : cost.costType(),
				cost == null ? null : cost.recipeId(), cost == null ? null : cost.recipeName(),
				cost == null ? null : cost.purchaseCost(), cost == null ? null : cost.unitCost(),
				cost == null ? null : cost.validFrom(), unitProfit, margin);
	}

	/**
	 * Taxas de uma venda no site: impostos, perda, taxa de pagamento e custo do
	 * site por unidade.
	 *
	 * @param settings taxas da empresa
	 * @return taxas da venda
	 */
	static SaleProfitCalculator.SaleRates siteRates(PricingSettings settings) {
		return new SaleProfitCalculator.SaleRates(settings.taxPercent(), settings.lossPercent(),
				settings.paymentFeePercent(), BigDecimal.ZERO, BigDecimal.ZERO, settings.siteCost());
	}

	/**
	 * Preenche o nome da ficha no custo.
	 *
	 * @param cost custo
	 * @return custo com nome da ficha
	 */
	private ProductCost withRecipeName(ProductCost cost) {
		if (cost.recipeId() == null || cost.recipeName() != null) {
			return cost;
		}
		String name = recipeGateway.findById(cost.recipeId()).map(PricingRecipe::name).orElse(null);
		return new ProductCost(cost.id(), cost.variantId(), cost.costType(), cost.recipeId(), name,
				cost.purchaseCost(), cost.unitCost(), cost.validFrom(), cost.createdBy());
	}

	/**
	 * Rótulo da variante (cor / tamanho).
	 *
	 * @param variant variante
	 * @return rótulo ou nulo
	 */
	private static String variantLabel(ProductVariant variant) {
		List<String> parts = new ArrayList<>();
		if (variant.getColor() != null && !variant.getColor().isBlank()) {
			parts.add(variant.getColor());
		}
		if (variant.getSize() != null && !variant.getSize().isBlank()) {
			parts.add(variant.getSize());
		}
		return parts.isEmpty() ? null : String.join(" / ", parts);
	}

	/**
	 * Identificador do usuário que registrou.
	 *
	 * @param principal usuário
	 * @return identificador ou nulo
	 */
	private static String actor(UserPrincipal principal) {
		return principal == null ? null : principal.getId();
	}
}
