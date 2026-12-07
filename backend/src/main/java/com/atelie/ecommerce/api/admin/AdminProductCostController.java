package com.atelie.ecommerce.api.admin;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.finance.ProductCostHistoryResponse;
import com.atelie.ecommerce.application.dto.finance.ProductCostRequest;
import com.atelie.ecommerce.application.dto.finance.ProductCostResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.finance.ProductCostService;

/**
 * Endpoints administrativos do custo dos produtos do catálogo (somente
 * Financeiro: o preço do produto não é alterado).
 */
@RestController
@RequestMapping("/api/admin/finance/product-costs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminProductCostController {

	private static final int MAX_VARIANTS_PER_REQUEST = 100;

	private final ProductCostService productCostService;

	/**
	 * Custo vigente e lucro no preço atual das variantes informadas.
	 *
	 * @param variantIds variantes (até 100 por chamada)
	 * @return linhas com ou sem custo
	 */
	@GetMapping
	public ResponseEntity<List<ProductCostResponse>> list(
			@RequestParam(name = "variantIds", required = false) List<UUID> variantIds) {
		List<UUID> limited = variantIds == null ? List.of()
				: variantIds.stream().distinct().limit(MAX_VARIANTS_PER_REQUEST).toList();
		return ResponseEntity.ok(productCostService.listByVariants(limited));
	}

	/**
	 * Produtos ativos ainda sem custo.
	 *
	 * @return variantes sem custo
	 */
	@GetMapping("/missing")
	public ResponseEntity<List<ProductCostResponse>> missing() {
		return ResponseEntity.ok(productCostService.listWithoutCost());
	}

	/**
	 * Histórico de custos de uma variante.
	 *
	 * @param variantId variante
	 * @return registros do mais antigo ao mais novo
	 */
	@GetMapping("/{variantId}/history")
	public ResponseEntity<List<ProductCostHistoryResponse>> history(@PathVariable UUID variantId) {
		return ResponseEntity.ok(productCostService.history(variantId).stream()
				.map(ProductCostHistoryResponse::from).toList());
	}

	/**
	 * Define o custo vigente de uma variante (novo registro no histórico).
	 *
	 * @param variantId variante
	 * @param request   tipo e valores
	 * @param principal usuário autenticado
	 * @return variante com custo e lucro no preço atual
	 */
	@PutMapping("/{variantId}")
	public ResponseEntity<ProductCostResponse> save(@PathVariable UUID variantId,
			@RequestBody ProductCostRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(productCostService.save(variantId, request, principal));
	}
}
