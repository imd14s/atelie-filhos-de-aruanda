package com.atelie.ecommerce.api.admin;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.finance.ExpenseRequest;
import com.atelie.ecommerce.application.dto.finance.ExpenseResponse;
import com.atelie.ecommerce.application.dto.finance.FinanceSettingsRequest;
import com.atelie.ecommerce.application.dto.finance.FinanceSettingsResponse;
import com.atelie.ecommerce.application.dto.finance.FinanceSummaryResponse;
import com.atelie.ecommerce.application.dto.finance.ManualSaleRequest;
import com.atelie.ecommerce.application.dto.finance.ManualSaleResponse;
import com.atelie.ecommerce.application.dto.finance.SalesOriginRequest;
import com.atelie.ecommerce.application.dto.finance.SalesOriginResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.finance.FinanceService;
import com.atelie.ecommerce.application.service.finance.FinanceSummaryService;

/**
 * Endpoints administrativos do controle financeiro.
 *
 * <p>
 * Todas as rotas exigem o papel {@code ADMIN}. Vendas manuais, despesas e
 * origens são cadastradas manualmente pelo ateliê; o VGV do site é lido dos
 * pedidos pagos. Toda escrita é registrada na auditoria.
 * </p>
 */
@RestController
@RequestMapping("/api/admin/finance")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminFinanceController {

	private final FinanceService financeService;
	private final FinanceSummaryService financeSummaryService;

	/**
	 * Devolve os totais financeiros do período escolhido.
	 *
	 * @param period   período desejado (7d, 30d ou 90d)
	 * @param originId origem exata para recortar todos os indicadores, ou nula
	 * @return resumo financeiro consolidado
	 */
	@GetMapping("/summary")
	public ResponseEntity<FinanceSummaryResponse> summary(
			@RequestParam(name = "period", required = false, defaultValue = "30d") String period,
			@RequestParam(name = "originId", required = false) UUID originId) {
		return ResponseEntity.ok(FinanceSummaryResponse.from(financeSummaryService.summary(period, originId)));
	}

	/**
	 * Lista as vendas manuais com filtros opcionais.
	 *
	 * @param startDate data inicial (inclusiva) ou nula
	 * @param endDate   data final (inclusiva) ou nula
	 * @param originId  origem exata ou nula
	 * @param query     trecho de título ou SKU ou nulo
	 * @param pageable  paginação e ordenação
	 * @return página de vendas manuais
	 */
	@GetMapping("/sales")
	public ResponseEntity<Page<ManualSaleResponse>> listSales(
			@RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
			@RequestParam(name = "originId", required = false) UUID originId,
			@RequestParam(name = "q", required = false) String query, Pageable pageable) {
		return ResponseEntity.ok(financeService.listSales(startDate, endDate, originId, query, pageable));
	}

	/**
	 * Registra uma venda manual.
	 *
	 * @param request   dados da venda
	 * @param principal usuário autenticado
	 * @return venda criada
	 */
	@PostMapping("/sales")
	public ResponseEntity<ManualSaleResponse> createSale(@Valid @RequestBody ManualSaleRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(financeService.createSale(request, principal));
	}

	/**
	 * Edita uma venda manual existente.
	 *
	 * @param saleId    identificador da venda
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return venda atualizada
	 */
	@PutMapping("/sales/{id}")
	public ResponseEntity<ManualSaleResponse> updateSale(@PathVariable("id") UUID saleId,
			@Valid @RequestBody ManualSaleRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(financeService.updateSale(saleId, request, principal));
	}

	/**
	 * Exclui uma venda manual e devolve o estoque quando a baixa foi aplicada.
	 *
	 * @param saleId    identificador da venda
	 * @param principal usuário autenticado
	 * @return resposta sem conteúdo
	 */
	@DeleteMapping("/sales/{id}")
	public ResponseEntity<Void> deleteSale(@PathVariable("id") UUID saleId,
			@AuthenticationPrincipal UserPrincipal principal) {
		financeService.deleteSale(saleId, principal);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Lista as despesas com filtros opcionais.
	 *
	 * @param startDate data inicial (inclusiva) ou nula
	 * @param endDate   data final (inclusiva) ou nula
	 * @param originId  origem exata ou nula
	 * @param query     trecho do motivo ou nulo
	 * @param pageable  paginação e ordenação
	 * @return página de despesas
	 */
	@GetMapping("/expenses")
	public ResponseEntity<Page<ExpenseResponse>> listExpenses(
			@RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
			@RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
			@RequestParam(name = "originId", required = false) UUID originId,
			@RequestParam(name = "q", required = false) String query, Pageable pageable) {
		return ResponseEntity.ok(financeService.listExpenses(startDate, endDate, originId, query, pageable));
	}

	/**
	 * Registra uma despesa operacional.
	 *
	 * @param request   dados da despesa
	 * @param principal usuário autenticado
	 * @return despesa criada
	 */
	@PostMapping("/expenses")
	public ResponseEntity<ExpenseResponse> createExpense(@Valid @RequestBody ExpenseRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(financeService.createExpense(request, principal));
	}

	/**
	 * Edita uma despesa operacional existente.
	 *
	 * @param expenseId identificador da despesa
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return despesa atualizada
	 */
	@PutMapping("/expenses/{id}")
	public ResponseEntity<ExpenseResponse> updateExpense(@PathVariable("id") UUID expenseId,
			@Valid @RequestBody ExpenseRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(financeService.updateExpense(expenseId, request, principal));
	}

	/**
	 * Exclui uma despesa operacional.
	 *
	 * @param expenseId identificador da despesa
	 * @param principal usuário autenticado
	 * @return resposta sem conteúdo
	 */
	@DeleteMapping("/expenses/{id}")
	public ResponseEntity<Void> deleteExpense(@PathVariable("id") UUID expenseId,
			@AuthenticationPrincipal UserPrincipal principal) {
		financeService.deleteExpense(expenseId, principal);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Lista as origens de venda e despesa cadastradas.
	 *
	 * @return origens em ordem alfabética
	 */
	@GetMapping("/origins")
	public ResponseEntity<List<SalesOriginResponse>> listOrigins() {
		return ResponseEntity.ok(financeService.listOrigins());
	}

	/**
	 * Cria uma origem de venda/despesa.
	 *
	 * @param request   dados da origem
	 * @param principal usuário autenticado
	 * @return origem criada
	 */
	@PostMapping("/origins")
	public ResponseEntity<SalesOriginResponse> createOrigin(@Valid @RequestBody SalesOriginRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(financeService.createOrigin(request, principal));
	}

	/**
	 * Edita uma origem de venda/despesa.
	 *
	 * @param originId  identificador da origem
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return origem atualizada
	 */
	@PutMapping("/origins/{id}")
	public ResponseEntity<SalesOriginResponse> updateOrigin(@PathVariable("id") UUID originId,
			@Valid @RequestBody SalesOriginRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(financeService.updateOrigin(originId, request, principal));
	}

	/**
	 * Exclui uma origem que não esteja em uso.
	 *
	 * @param originId  identificador da origem
	 * @param principal usuário autenticado
	 * @return resposta sem conteúdo
	 */
	@DeleteMapping("/origins/{id}")
	public ResponseEntity<Void> deleteOrigin(@PathVariable("id") UUID originId,
			@AuthenticationPrincipal UserPrincipal principal) {
		financeService.deleteOrigin(originId, principal);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Lê os parâmetros financeiros globais.
	 *
	 * @return configuração atual
	 */
	@GetMapping("/settings")
	public ResponseEntity<FinanceSettingsResponse> getSettings() {
		return ResponseEntity.ok(financeService.getSettings());
	}

	/**
	 * Salva a margem estimada do site.
	 *
	 * @param request   nova configuração
	 * @param principal usuário autenticado
	 * @return configuração salva
	 */
	@PutMapping("/settings")
	public ResponseEntity<FinanceSettingsResponse> updateSettings(@Valid @RequestBody FinanceSettingsRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(financeService.updateSettings(request, principal));
	}
}
