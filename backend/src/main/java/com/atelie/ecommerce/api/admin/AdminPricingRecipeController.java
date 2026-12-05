package com.atelie.ecommerce.api.admin;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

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
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.finance.PricingRecipeRequest;
import com.atelie.ecommerce.application.dto.finance.PricingRecipeResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.finance.PricingService;

/**
 * Endpoints administrativos para fichas técnicas de precificação.
 */
@RestController
@RequestMapping("/api/admin/finance/recipes")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPricingRecipeController {

	private final PricingService pricingService;

	/**
	 * Lista todas as fichas de precificação em ordem alfabética.
	 *
	 * @return lista de fichas com preço sugerido calculado
	 */
	@GetMapping
	public ResponseEntity<List<PricingRecipeResponse>> listAll() {
		return ResponseEntity.ok(pricingService.listAll());
	}

	/**
	 * Simula custos e preço sugerido sem gravar a ficha.
	 *
	 * @param request parâmetros da ficha
	 * @return resultado detalhado da simulação
	 */
	@PostMapping("/simulate")
	public ResponseEntity<PricingRecipeResponse> simulate(@Valid @RequestBody PricingRecipeRequest request) {
		return ResponseEntity.ok(pricingService.simulate(request));
	}

	/**
	 * Cria e grava uma nova ficha técnica de precificação.
	 *
	 * @param request   dados da ficha
	 * @param principal usuário autenticado
	 * @return ficha criada
	 */
	@PostMapping
	public ResponseEntity<PricingRecipeResponse> create(@Valid @RequestBody PricingRecipeRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(pricingService.create(request, principal));
	}

	/**
	 * Atualiza uma ficha técnica existente.
	 *
	 * @param recipeId  identificador da ficha
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return ficha atualizada
	 */
	@PutMapping("/{id}")
	public ResponseEntity<PricingRecipeResponse> update(@PathVariable("id") UUID recipeId,
			@Valid @RequestBody PricingRecipeRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(pricingService.update(recipeId, request, principal));
	}

	/**
	 * Exclui uma ficha técnica de precificação.
	 *
	 * @param recipeId  identificador da ficha
	 * @param principal usuário autenticado
	 * @return resposta sem conteúdo
	 */
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable("id") UUID recipeId,
			@AuthenticationPrincipal UserPrincipal principal) {
		pricingService.delete(recipeId, principal);
		return ResponseEntity.noContent().build();
	}
}
