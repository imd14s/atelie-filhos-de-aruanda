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

import com.atelie.ecommerce.application.dto.finance.SupplyRequest;
import com.atelie.ecommerce.application.dto.finance.SupplyResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.finance.SupplyService;

/**
 * Endpoints administrativos para cadastro e manutenção de insumos.
 */
@RestController
@RequestMapping("/api/admin/finance/supplies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSupplyController {

	private final SupplyService supplyService;

	/**
	 * Lista todos os insumos cadastrados em ordem alfabética.
	 *
	 * @return lista de insumos
	 */
	@GetMapping
	public ResponseEntity<List<SupplyResponse>> listAll() {
		return ResponseEntity.ok(supplyService.listAll());
	}

	/**
	 * Cadastra um novo insumo de produção.
	 *
	 * @param request   dados do insumo
	 * @param principal usuário autenticado
	 * @return insumo criado
	 */
	@PostMapping
	public ResponseEntity<SupplyResponse> create(@Valid @RequestBody SupplyRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(supplyService.create(request, principal));
	}

	/**
	 * Atualiza um insumo existente.
	 *
	 * @param supplyId  identificador do insumo
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return insumo atualizado
	 */
	@PutMapping("/{id}")
	public ResponseEntity<SupplyResponse> update(@PathVariable("id") UUID supplyId,
			@Valid @RequestBody SupplyRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(supplyService.update(supplyId, request, principal));
	}

	/**
	 * Remove um insumo que não esteja vinculado a fichas técnicas.
	 *
	 * @param supplyId  identificador do insumo
	 * @param principal usuário autenticado
	 * @return resposta sem conteúdo
	 */
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable("id") UUID supplyId,
			@AuthenticationPrincipal UserPrincipal principal) {
		supplyService.delete(supplyId, principal);
		return ResponseEntity.noContent().build();
	}
}
