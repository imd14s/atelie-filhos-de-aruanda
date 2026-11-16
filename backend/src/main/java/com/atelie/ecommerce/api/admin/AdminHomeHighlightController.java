package com.atelie.ecommerce.api.admin;

import java.util.List;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.dto.catalog.home.HomeHighlightResponse;
import com.atelie.ecommerce.application.dto.catalog.home.UpdateHomeHighlightsRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse;
import com.atelie.ecommerce.application.service.catalog.home.HomeHighlightService;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

/**
 * Controller administrativo dos destaques da Home. Permite ao admin montar a
 * lista de variantes destacadas e a ordem em que aparecem no carrossel da loja.
 */
@RestController
@RequestMapping("/api/admin/home-highlights")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminHomeHighlightController {

	private final HomeHighlightService homeHighlightService;
	private final ProductVariantService productVariantService;
	private final ProductResponseMapper responseMapper;

	/**
	 * Lista os destaques na ordem de exibição, incluindo variantes inativas
	 * (o admin precisa ver tudo que marcou para poder desmarcar).
	 *
	 * @return Lista de destaques ordenados.
	 */
	@GetMapping
	public ResponseEntity<List<HomeHighlightResponse>> listHighlights() {
		return ResponseEntity.ok(homeHighlightService.listHighlights(true));
	}

	/**
	 * Substitui a lista completa de destaques pela ordem informada.
	 *
	 * @param request
	 *            Ids das variantes destacadas na ordem desejada.
	 * @return Lista de destaques persistida.
	 */
	@PutMapping
	public ResponseEntity<List<HomeHighlightResponse>> replaceHighlights(
			@Valid @RequestBody UpdateHomeHighlightsRequest request) {
		return ResponseEntity.ok(homeHighlightService.replaceHighlights(request.variantIds()));
	}

	/**
	 * Lista as variantes do catálogo para a tela de seleção de destaques.
	 *
	 * @param query
	 *            Termo de busca por título, cor, tamanho ou SKU.
	 * @param pageable
	 *            Paginação da busca.
	 * @return Página de variantes candidatas a destaque.
	 */
	@GetMapping("/candidates")
	public ResponseEntity<Page<ProductVariantResponse>> listCandidates(
			@RequestParam(value = "q", required = false) String query, Pageable pageable) {
		Page<ProductVariant> variants = productVariantService.searchAndFilterVariants(query, null, null, pageable);
		return ResponseEntity.ok(variants.map(responseMapper::toVariantResponse));
	}
}
