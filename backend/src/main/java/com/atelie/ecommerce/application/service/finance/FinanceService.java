package com.atelie.ecommerce.application.service.finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.finance.ExpenseRequest;
import com.atelie.ecommerce.application.dto.finance.ExpenseResponse;
import com.atelie.ecommerce.application.dto.finance.FinanceSettingsRequest;
import com.atelie.ecommerce.application.dto.finance.FinanceSettingsResponse;
import com.atelie.ecommerce.application.dto.finance.ManualSaleRequest;
import com.atelie.ecommerce.application.dto.finance.ManualSaleResponse;
import com.atelie.ecommerce.application.dto.finance.SalesOriginRequest;
import com.atelie.ecommerce.application.dto.finance.SalesOriginResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.InsufficientStockException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.ExpenseGateway;
import com.atelie.ecommerce.domain.finance.gateway.FinanceSettingsGateway;
import com.atelie.ecommerce.domain.finance.gateway.ManualSaleGateway;
import com.atelie.ecommerce.domain.finance.gateway.SalesChannelGateway;
import com.atelie.ecommerce.domain.finance.gateway.SalesOriginGateway;
import com.atelie.ecommerce.domain.finance.model.Expense;
import com.atelie.ecommerce.domain.finance.model.FinanceSettings;
import com.atelie.ecommerce.domain.finance.model.ManualSale;
import com.atelie.ecommerce.domain.finance.model.PricingSettings;
import com.atelie.ecommerce.domain.finance.model.SalePaymentMethod;
import com.atelie.ecommerce.domain.finance.model.SaleProfitCalculator;
import com.atelie.ecommerce.domain.finance.model.SalesChannel;
import com.atelie.ecommerce.domain.finance.model.SalesOrigin;
import com.atelie.ecommerce.domain.inventory.MovementType;

/**
 * Casos de uso do controle financeiro: vendas manuais, despesas, origens,
 * parâmetros e movimentação de estoque vinculada.
 *
 * <p>
 * Valores monetários são sempre arredondados com {@code HALF_UP} em duas casas.
 * A margem é armazenada em fração (0.5 = 50%). Toda escrita registra auditoria
 * no recurso {@code FINANCE}.
 * </p>
 */
@Service
@RequiredArgsConstructor
public class FinanceService {

	/** Fuso oficial dos cortes de dia e mês do controle financeiro. */
	public static final ZoneId SAO_PAULO_ZONE = ZoneId.of("America/Sao_Paulo");

	private static final String STOCK_REASON = "Venda manual";
	private static final String AUDIT_RESOURCE_LABEL = "Venda manual";

	private final ManualSaleGateway manualSaleGateway;
	private final ExpenseGateway expenseGateway;
	private final SalesOriginGateway salesOriginGateway;
	private final FinanceSettingsGateway financeSettingsGateway;
	private final InventoryService inventoryService;
	private final AuditService auditService;
	private final PricingSettingsService pricingSettingsService;
	private final SalesChannelGateway salesChannelGateway;

	/**
	 * Lista vendas manuais com filtros opcionais.
	 *
	 * @param startDate data inicial (inclusiva) ou nula
	 * @param endDate   data final (inclusiva) ou nula
	 * @param originId  origem exata ou nula
	 * @param query     trecho de título/SKU ou nulo
	 * @param pageable  paginação e ordenação
	 * @return página de vendas
	 */
	@Transactional(readOnly = true)
	public Page<ManualSaleResponse> listSales(LocalDate startDate, LocalDate endDate, UUID originId, String query,
			Pageable pageable) {
		return manualSaleGateway.search(startDate, endDate, originId, query, pageable).map(ManualSaleResponse::from);
	}

	/**
	 * Registra uma venda manual e, quando aplicável, baixa o estoque da variante.
	 *
	 * @param request   dados da venda
	 * @param principal usuário autenticado que está lançando
	 * @return venda criada
	 */
	@Transactional
	public ManualSaleResponse createSale(ManualSaleRequest request, UserPrincipal principal) {
		SalesOrigin origin = requireOrigin(request.originId());
		boolean affectsStock = request.affectsStock() == null || request.affectsStock();

		ManualSale sale = buildSale(null, request, origin, affectsStock, false, request.variantId(), principal,
				null);
		ManualSale saved = manualSaleGateway.save(sale);

		if (affectsStock && saved.variantId() != null) {
			applyStockOut(saved.variantId(), saved.quantity(), saved.id());
			saved = manualSaleGateway.save(saved.withStockApplied(true));
		}

		auditService.log(AuditAction.CREATE, AuditResource.FINANCE, saved.id().toString(),
				AUDIT_RESOURCE_LABEL + " criada: " + saved.productTitle() + " (" + saved.quantity() + " un) - R$ "
						+ saved.grossValue(),
				principal);
		return ManualSaleResponse.from(saved);
	}

	/**
	 * Edita uma venda manual e reconcilia o estoque quando necessário.
	 *
	 * @param saleId    identificador da venda
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return venda atualizada
	 */
	@Transactional
	public ManualSaleResponse updateSale(UUID saleId, ManualSaleRequest request, UserPrincipal principal) {
		ManualSale existing = manualSaleGateway.findById(saleId)
				.orElseThrow(() -> new NotFoundException("Venda manual não encontrada"));
		SalesOrigin origin = requireOrigin(request.originId());

		boolean affectsStock = request.affectsStock() == null || request.affectsStock();

		boolean stockApplied = reconcileStock(existing, request.variantId(), request.quantity(), affectsStock,
				saleId.toString());

		ManualSale updated = buildSale(existing.id(), request, origin, affectsStock, stockApplied,
				request.variantId(), principal, existing);
		ManualSale saved = manualSaleGateway.save(updated);

		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, saved.id().toString(),
				AUDIT_RESOURCE_LABEL + " atualizada: " + saved.productTitle() + " (" + saved.quantity() + " un) - R$ "
						+ saved.grossValue(),
				principal);
		return ManualSaleResponse.from(saved);
	}

	/**
	 * Exclui uma venda manual e devolve o estoque quando a baixa foi aplicada.
	 *
	 * @param saleId    identificador da venda
	 * @param principal usuário autenticado
	 */
	@Transactional
	public void deleteSale(UUID saleId, UserPrincipal principal) {
		ManualSale existing = manualSaleGateway.findById(saleId)
				.orElseThrow(() -> new NotFoundException("Venda manual não encontrada"));

		if (existing.stockApplied() && existing.variantId() != null) {
			inventoryService.addMovement(existing.variantId(), MovementType.IN, existing.quantity(),
					"Devolução de venda manual", saleId.toString());
		}

		manualSaleGateway.deleteById(saleId);
		auditService.log(AuditAction.DELETE, AuditResource.FINANCE, saleId.toString(),
				AUDIT_RESOURCE_LABEL + " excluída: " + existing.productTitle(), principal);
	}

	/**
	 * Lista despesas com filtros opcionais.
	 *
	 * @param startDate data inicial (inclusiva) ou nula
	 * @param endDate   data final (inclusiva) ou nula
	 * @param originId  origem exata ou nula
	 * @param query     trecho do motivo ou nulo
	 * @param pageable  paginação e ordenação
	 * @return página de despesas
	 */
	@Transactional(readOnly = true)
	public Page<ExpenseResponse> listExpenses(LocalDate startDate, LocalDate endDate, UUID originId, String query,
			Pageable pageable) {
		return expenseGateway.search(startDate, endDate, originId, query, pageable).map(ExpenseResponse::from);
	}

	/**
	 * Registra uma despesa operacional.
	 *
	 * @param request   dados da despesa
	 * @param principal usuário autenticado
	 * @return despesa criada
	 */
	@Transactional
	public ExpenseResponse createExpense(ExpenseRequest request, UserPrincipal principal) {
		SalesOrigin origin = requireOrigin(request.originId());
		Expense expense = new Expense(null, request.expenseDate(), request.reason().trim(), origin.id(),
				origin.name(), money(request.amount()), request.notes(),
				principal == null ? null : principal.getId(), null);
		Expense saved = expenseGateway.save(expense);
		auditService.log(AuditAction.CREATE, AuditResource.FINANCE, saved.id().toString(),
				"Despesa criada: " + saved.reason() + " - R$ " + saved.amount(), principal);
		return ExpenseResponse.from(saved);
	}

	/**
	 * Edita uma despesa operacional.
	 *
	 * @param expenseId identificador da despesa
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return despesa atualizada
	 */
	@Transactional
	public ExpenseResponse updateExpense(UUID expenseId, ExpenseRequest request, UserPrincipal principal) {
		Expense existing = expenseGateway.findById(expenseId)
				.orElseThrow(() -> new NotFoundException("Despesa não encontrada"));
		SalesOrigin origin = requireOrigin(request.originId());
		Expense updated = new Expense(existing.id(), request.expenseDate(), request.reason().trim(), origin.id(),
				origin.name(), money(request.amount()), request.notes(), existing.createdBy(), existing.createdAt());
		Expense saved = expenseGateway.save(updated);
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, saved.id().toString(),
				"Despesa atualizada: " + saved.reason() + " - R$ " + saved.amount(), principal);
		return ExpenseResponse.from(saved);
	}

	/**
	 * Exclui uma despesa operacional.
	 *
	 * @param expenseId identificador da despesa
	 * @param principal usuário autenticado
	 */
	@Transactional
	public void deleteExpense(UUID expenseId, UserPrincipal principal) {
		Expense existing = expenseGateway.findById(expenseId)
				.orElseThrow(() -> new NotFoundException("Despesa não encontrada"));
		expenseGateway.deleteById(expenseId);
		auditService.log(AuditAction.DELETE, AuditResource.FINANCE, expenseId.toString(),
				"Despesa excluída: " + existing.reason(), principal);
	}

	/**
	 * Lista as origens cadastradas.
	 *
	 * @return origens em ordem alfabética
	 */
	@Transactional(readOnly = true)
	public List<SalesOriginResponse> listOrigins() {
		return salesOriginGateway.findAll().stream().map(SalesOriginResponse::from).toList();
	}

	/**
	 * Cria uma origem de venda/despesa.
	 *
	 * @param request   dados da origem
	 * @param principal usuário autenticado
	 * @return origem criada
	 */
	@Transactional
	public SalesOriginResponse createOrigin(SalesOriginRequest request, UserPrincipal principal) {
		String name = normalizeOriginName(request.name());
		ensureOriginNameAvailable(name, null);
		SalesOrigin saved = salesOriginGateway.save(new SalesOrigin(null, name,
				request.active() == null || request.active(), requireChannel(request.channelId())));
		auditService.log(AuditAction.CREATE, AuditResource.FINANCE, saved.id().toString(),
				"Origem financeira criada: " + saved.name(), principal);
		return SalesOriginResponse.from(saved);
	}

	/**
	 * Edita uma origem de venda/despesa.
	 *
	 * @param originId  identificador da origem
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return origem atualizada
	 */
	@Transactional
	public SalesOriginResponse updateOrigin(UUID originId, SalesOriginRequest request, UserPrincipal principal) {
		SalesOrigin existing = salesOriginGateway.findById(originId)
				.orElseThrow(() -> new NotFoundException("Origem não encontrada"));
		String name = normalizeOriginName(request.name());
		ensureOriginNameAvailable(name, originId);
		SalesOrigin saved = salesOriginGateway.save(new SalesOrigin(existing.id(), name,
				request.active() == null ? existing.active() : request.active(),
				requireChannel(request.channelId())));
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, saved.id().toString(),
				"Origem financeira atualizada: " + saved.name(), principal);
		return SalesOriginResponse.from(saved);
	}

	/**
	 * Exclui uma origem que não esteja em uso.
	 *
	 * @param originId  identificador da origem
	 * @param principal usuário autenticado
	 */
	@Transactional
	public void deleteOrigin(UUID originId, UserPrincipal principal) {
		SalesOrigin existing = salesOriginGateway.findById(originId)
				.orElseThrow(() -> new NotFoundException("Origem não encontrada"));
		if (manualSaleGateway.existsByOriginId(originId) || expenseGateway.existsByOriginId(originId)) {
			throw new ConflictException("Esta origem está em uso e não pode ser excluída.");
		}
		salesOriginGateway.deleteById(originId);
		auditService.log(AuditAction.DELETE, AuditResource.FINANCE, originId.toString(),
				"Origem financeira excluída: " + existing.name(), principal);
	}

	/**
	 * Lê os parâmetros financeiros globais.
	 *
	 * @return configuração atual
	 */
	@Transactional(readOnly = true)
	public FinanceSettingsResponse getSettings() {
		return FinanceSettingsResponse.from(financeSettingsGateway.find().orElse(new FinanceSettings(null)));
	}

	/**
	 * Salva a margem estimada do site.
	 *
	 * @param request   nova configuração
	 * @param principal usuário autenticado
	 * @return configuração salva
	 */
	@Transactional
	public FinanceSettingsResponse updateSettings(FinanceSettingsRequest request, UserPrincipal principal) {
		FinanceSettings saved = financeSettingsGateway.save(new FinanceSettings(request.siteMarginPercent()));
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, "settings",
				"Margem do site atualizada para " + saved.siteMarginPercent(), principal);
		return FinanceSettingsResponse.from(saved);
	}

	/**
	 * Calcula o valor bruto de uma venda.
	 *
	 * @param unitPrice preço unitário
	 * @param quantity  quantidade vendida
	 * @return valor bruto arredondado em duas casas
	 */
	public static BigDecimal calculateGrossValue(BigDecimal unitPrice, Integer quantity) {
		BigDecimal safePrice = unitPrice == null ? BigDecimal.ZERO : unitPrice;
		int safeQuantity = quantity == null ? 0 : quantity;
		return money(safePrice.multiply(BigDecimal.valueOf(safeQuantity)));
	}

	/**
	 * Lucro estimado pela margem informada (regra antiga, anterior ao lucro real).
	 * Mantido só como referência das vendas antigas; o lucro de uma venda agora
	 * vem de {@link SaleProfitCalculator}.
	 *
	 * @param grossValue    valor bruto
	 * @param marginPercent margem em fração
	 * @return lucro estimado arredondado em duas casas
	 */
	public static BigDecimal calculateProfit(BigDecimal grossValue, BigDecimal marginPercent) {
		BigDecimal safeGross = grossValue == null ? BigDecimal.ZERO : grossValue;
		BigDecimal safeMargin = marginPercent == null ? BigDecimal.ZERO : marginPercent;
		return money(safeGross.multiply(safeMargin));
	}

	/**
	 * Arredonda um valor monetário em duas casas com HALF_UP.
	 *
	 * @param value valor original
	 * @return valor arredondado
	 */
	public static BigDecimal money(BigDecimal value) {
		return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
	}

	/**
	 * Confere que o canal informado para a origem existe.
	 *
	 * @param channelId canal ou nulo
	 * @return o próprio identificador (ou nulo)
	 */
	private UUID requireChannel(UUID channelId) {
		if (channelId != null && salesChannelGateway.findById(channelId).isEmpty()) {
			throw new NotFoundException("Canal de venda não encontrado");
		}
		return channelId;
	}

	/**
	 * Busca a origem informada, lançando erro de negócio quando não existir.
	 *
	 * @param originId identificador da origem
	 * @return origem encontrada
	 */
	private SalesOrigin requireOrigin(UUID originId) {
		return salesOriginGateway.findById(originId)
				.orElseThrow(() -> new NotFoundException("Origem não encontrada"));
	}

	/**
	 * Monta o modelo de domínio de uma venda com o lucro real: receita − custo do
	 * produto − custos variáveis (impostos, perda, taxa de pagamento conforme a
	 * forma de pagamento e taxas do canal ligado à origem). As taxas usadas ficam
	 * congeladas na venda.
	 *
	 * @param id           identificador (nulo na criação)
	 * @param request      dados recebidos
	 * @param origin       origem já validada
	 * @param affectsStock indica se baixa estoque
	 * @param stockApplied indica se a baixa já foi aplicada
	 * @param variantId    variante vinculada
	 * @param principal    usuário autenticado
	 * @param existing     venda original (nula na criação)
	 * @return venda pronta para persistir
	 */
	private ManualSale buildSale(UUID id, ManualSaleRequest request, SalesOrigin origin, boolean affectsStock,
			boolean stockApplied, UUID variantId, UserPrincipal principal, ManualSale existing) {
		BigDecimal grossValue = calculateGrossValue(request.unitPrice(), request.quantity());
		BigDecimal unitCost = request.unitCost() == null ? null : money(request.unitCost());
		SaleProfitCalculator.SaleRates rates = saleRates(origin, request.paymentMethod());
		SaleProfitCalculator.ProfitResult result = SaleProfitCalculator.calculate(grossValue, request.quantity(),
				unitCost, rates);
		return new ManualSale(id, request.saleDate(), request.quantity(), variantId, request.productTitle().trim(),
				request.productSku(), request.variantLabel(), request.productImageUrl(), money(request.unitPrice()),
				grossValue, origin.id(), origin.name(), null, null, affectsStock, stockApplied, request.notes(),
				existing != null ? existing.createdBy() : (principal == null ? null : principal.getId()),
				existing != null ? existing.createdAt() : null, unitCost, request.paymentMethod(), rates,
				result.variableCosts(), result.profit(), result.realizedMargin());
	}

	/**
	 * Taxas de uma venda manual: impostos e perda da empresa sempre; taxa de
	 * pagamento só quando a forma de pagamento cobra (PIX e cartão); taxas do
	 * canal quando a origem estiver ligada a um canal. Sem custo do site.
	 *
	 * @param origin        origem da venda
	 * @param paymentMethod forma de pagamento
	 * @return taxas da venda
	 */
	private SaleProfitCalculator.SaleRates saleRates(SalesOrigin origin, SalePaymentMethod paymentMethod) {
		PricingSettings settings = pricingSettingsService.currentSettings();
		BigDecimal paymentFee = paymentMethod != null && paymentMethod.chargesPaymentFee()
				? settings.paymentFeePercent()
				: BigDecimal.ZERO;
		BigDecimal channelPercent = BigDecimal.ZERO;
		BigDecimal channelFixed = BigDecimal.ZERO;
		if (origin.channelId() != null) {
			SalesChannel channel = salesChannelGateway.findById(origin.channelId())
					.orElseThrow(() -> new NotFoundException("Canal de venda ligado à origem não encontrado"));
			channelPercent = channel.totalPercentFees();
			channelFixed = channel.totalFixedFees();
		}
		return new SaleProfitCalculator.SaleRates(settings.taxPercent(), settings.lossPercent(), paymentFee,
				channelPercent, channelFixed, BigDecimal.ZERO);
	}

	/**
	 * Reconcilia o estoque entre o estado atual e o novo estado da venda.
	 *
	 * @param existing    venda antes da edição
	 * @param newVariantId variante informada na edição
	 * @param newQuantity quantidade informada na edição
	 * @param affectsStock indica se a nova versão deve baixar estoque
	 * @param reference   identificador de referência do movimento
	 * @return verdadeiro quando o estoque ficou baixado
	 */
	private boolean reconcileStock(ManualSale existing, UUID newVariantId, Integer newQuantity, boolean affectsStock,
			String reference) {
		boolean wasApplied = existing.stockApplied() && existing.variantId() != null;
		boolean sameVariant = existing.variantId() != null && existing.variantId().equals(newVariantId);
		boolean shouldApply = affectsStock && newVariantId != null;

		if (wasApplied && !sameVariant) {
			inventoryService.addMovement(existing.variantId(), MovementType.IN, existing.quantity(),
					"Devolução de venda manual (edição)", reference);
		}

		if (wasApplied && sameVariant) {
			int delta = newQuantity - existing.quantity();
			if (delta > 0) {
				applyStockOut(newVariantId, delta, reference);
			} else if (delta < 0) {
				inventoryService.addMovement(newVariantId, MovementType.IN, -delta, "Ajuste de venda manual",
						reference);
			}
		} else if (shouldApply) {
			applyStockOut(newVariantId, newQuantity, reference);
		}

		return shouldApply;
	}

	/**
	 * Baixa estoque convertendo falta de saldo em conflito 409.
	 *
	 * @param variantId variante alvo
	 * @param quantity  quantidade a baixar
	 * @param reference identificador de referência
	 */
	private void applyStockOut(UUID variantId, Integer quantity, UUID reference) {
		applyStockOut(variantId, quantity, reference == null ? null : reference.toString());
	}

	/**
	 * Baixa estoque convertendo falta de saldo em conflito 409.
	 *
	 * @param variantId variante alvo
	 * @param quantity  quantidade a baixar
	 * @param reference identificador de referência em texto
	 */
	private void applyStockOut(UUID variantId, Integer quantity, String reference) {
		try {
			inventoryService.addMovement(variantId, MovementType.OUT, quantity, STOCK_REASON, reference);
		} catch (InsufficientStockException exception) {
			throw new ConflictException("Estoque insuficiente para esta venda. Registre sem baixar estoque ou ajuste a quantidade.");
		} catch (IllegalArgumentException exception) {
			throw new ConflictException("Não foi possível baixar o estoque: " + exception.getMessage());
		}
	}

	/**
	 * Valida se o nome da origem está disponível.
	 *
	 * @param name      nome normalizado
	 * @param currentId identificador da origem em edição (nulo na criação)
	 */
	private void ensureOriginNameAvailable(String name, UUID currentId) {
		salesOriginGateway.findByName(name).ifPresent(found -> {
			if (currentId == null || !found.id().equals(currentId)) {
				throw new ConflictException("Já existe uma origem com este nome.");
			}
		});
	}

	/**
	 * Normaliza o nome de uma origem para maiúsculas sem espaços nas pontas.
	 *
	 * @param name nome informado
	 * @return nome normalizado
	 */
	private String normalizeOriginName(String name) {
		return name == null ? "" : name.trim().toUpperCase();
	}
}
