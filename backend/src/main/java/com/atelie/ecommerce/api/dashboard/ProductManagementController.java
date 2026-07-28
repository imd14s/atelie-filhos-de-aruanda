package com.atelie.ecommerce.api.dashboard;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.atelie.ecommerce.api.catalog.product.mapper.ProductResponseMapper;
import com.atelie.ecommerce.application.dto.catalog.product.ProductResponse;
import com.atelie.ecommerce.application.service.catalog.product.ProductService;
import com.atelie.ecommerce.domain.catalog.model.Product;

/**
 * Controller para gestão de produtos no dashboard administrativo. Todos os
 * endpoints requerem permissão de ADMIN.
 */
@RestController
@RequestMapping("/api/dashboard/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ProductManagementController {

	private final ProductService productService;
	private final ProductResponseMapper productResponseMapper;

	/**
	 * Lista todos os produtos com paginação para o painel administrativo.
	 * Retorna produtos ativos e inativos (admin vê tudo).
	 *
	 * @param q
	 *            Optional search term.
	 * @param stockFilter
	 *            Optional stock filter.
	 * @param pageable
	 *            Parâmetros de paginação.
	 * @return Página de produtos.
	 */
	@GetMapping
	public Page<ProductResponse> listAll(@RequestParam(value = "q", required = false) String query,
			@RequestParam(required = false) String stockFilter, Pageable pageable) {
		return productService.searchAndFilterProducts(query, null, stockFilter, false, pageable)
				.map(productResponseMapper::toResponse);
	}

	/**
	 * Alterna o estado de alerta de um produto (PATCH parcial).
	 *
	 * @param id
	 *            ID do produto.
	 * @return Produto atualizado.
	 */
	@PatchMapping("/{id}/alert")
	public ResponseEntity<ProductResponse> toggleAlert(@PathVariable UUID id) {
		Product product = productService.toggleAlert(id);
		return ResponseEntity.ok(productResponseMapper.toResponse(product));
	}
}
