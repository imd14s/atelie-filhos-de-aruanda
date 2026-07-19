package com.atelie.ecommerce.api.catalog.product;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.dto.catalog.product.CreateVariantRequest;
import com.atelie.ecommerce.application.dto.catalog.product.ProductVariantResponse;
import com.atelie.ecommerce.application.dto.catalog.product.UpdateVariantRequest;
import com.atelie.ecommerce.application.service.catalog.product.ProductVariantService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

import io.swagger.v3.oas.annotations.Operation;

/**
 * Controller para gestão de variantes de produtos. Segue o padrão RESTful
 * entity separa as preocupações de domínio entity representação (API).
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Slf4j
public class ProductVariantController {

	private final ProductVariantService service;
	private final ProductResponseMapper responseMapper;

	/**
	 * Adiciona uma nova variante a um produto existente.
	 *
	 * @param productId
	 *            ID do produto pai.
	 * @param request
	 *            Dados da nova variante.
	 * @return DTO de resposta da variante criada.
	 */
	@PostMapping("/{productId}/variants")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<ProductVariantResponse> create(@PathVariable UUID productId,
			@RequestBody @Valid CreateVariantRequest request) {
		ProductVariant variant = service.create(productId, request);
		return ResponseEntity.ok(responseMapper.toVariantResponse(variant));
	}

	/**
	 * Partially updates a specific variant of a product.
	 *
	 * @param productId ID of the parent product.
	 * @param variantId ID of the variant to update.
	 * @param request   DTO with the fields to patch (nullable fields are skipped).
	 * @return DTO of the updated variant.
	 */
	@PatchMapping("/{productId}/variants/{variantId}")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Atualiza parcialmente uma variante específica")
	public ResponseEntity<ProductVariantResponse> update(
			@PathVariable UUID productId,
			@PathVariable UUID variantId,
			@RequestBody @Valid UpdateVariantRequest request) {
		ProductVariant variant = service.update(productId, variantId, request);
		return ResponseEntity.ok(responseMapper.toVariantResponse(variant));
	}

	/**
	 * Removes a specific variant from a product. Requires ADMIN role.
	 *
	 * @param productId the ID of the parent product; must not be null
	 * @param variantId the ID of the variant to remove; must not be null
	 * @return 204 No Content on successful deletion
	 */
	@DeleteMapping("/{productId}/variants/{variantId}")
	@PreAuthorize("hasRole('ADMIN')")
	@Operation(summary = "Remove uma variante específica do produto")
	public ResponseEntity<Void> delete(
			@PathVariable UUID productId,
			@PathVariable UUID variantId) {
		log.warn("[DELETE] Variant called — productId={}, variantId={}", productId, variantId);
		service.delete(productId, variantId);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Lista todas as variantes de um produto específico.
	 *
	 * @param productId
	 *            ID do produto pai.
	 * @param pageable
	 *            Informação de paginação.
	 * @return Página de DTOs de resposta das variantes.
	 */
	@GetMapping("/{productId}/variants")
	public ResponseEntity<Page<ProductVariantResponse>> listByProduct(@PathVariable UUID productId, Pageable pageable) {
		return ResponseEntity.ok(service.listByProduct(productId, pageable).map(responseMapper::toVariantResponse));
	}

	/**
	 * Lista todas as variantes do sistema com filtros globais.
	 *
	 * @param query
	 *            Termo de busca.
	 * @param categoryId
	 *            ID da categoria.
	 * @param stockFilter
	 *            Filtro de estoque (low, out).
	 * @param pageable
	 *            Paginação.
	 * @return Página de variantes filtradas.
	 */
	@GetMapping("/variants")
	public ResponseEntity<Page<ProductVariantResponse>> listAll(
			@RequestParam(value = "q", required = false) String query,
			@RequestParam(required = false) UUID categoryId,
			@RequestParam(required = false) String stockFilter,
			Pageable pageable) {
		return ResponseEntity.ok(service.searchAndFilterVariants(query, categoryId, stockFilter, pageable)
				.map(responseMapper::toVariantResponse));
	}
}
