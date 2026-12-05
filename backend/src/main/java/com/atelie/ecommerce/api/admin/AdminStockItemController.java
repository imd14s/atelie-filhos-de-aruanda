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

import com.atelie.ecommerce.application.dto.finance.StockItemRequest;
import com.atelie.ecommerce.application.dto.finance.StockItemResponse;
import com.atelie.ecommerce.application.dto.finance.StockMovementRequest;
import com.atelie.ecommerce.application.dto.finance.StockMovementResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.finance.StockItemService;

/**
 * Endpoints administrativos para itens avulsos de estoque e suas movimentações.
 */
@RestController
@RequestMapping("/api/admin/finance/stock-items")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminStockItemController {

	private final StockItemService stockItemService;

	/**
	 * Lista todos os itens avulsos de estoque ordenados alfabeticamente.
	 *
	 * @return lista de itens avulsos
	 */
	@GetMapping
	public ResponseEntity<List<StockItemResponse>> listAll() {
		return ResponseEntity.ok(stockItemService.listAll());
	}

	/**
	 * Cadastra um novo item avulso de estoque.
	 *
	 * @param request   dados do item
	 * @param principal usuário autenticado
	 * @return item criado
	 */
	@PostMapping
	public ResponseEntity<StockItemResponse> create(@Valid @RequestBody StockItemRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(stockItemService.create(request, principal));
	}

	/**
	 * Atualiza os dados cadastrais de um item avulso.
	 *
	 * @param stockItemId identificador do item
	 * @param request     novos dados
	 * @param principal   usuário autenticado
	 * @return item atualizado
	 */
	@PutMapping("/{id}")
	public ResponseEntity<StockItemResponse> update(@PathVariable("id") UUID stockItemId,
			@Valid @RequestBody StockItemRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(stockItemService.update(stockItemId, request, principal));
	}

	/**
	 * Remove um item avulso de estoque.
	 *
	 * @param stockItemId identificador do item
	 * @param principal   usuário autenticado
	 * @return resposta sem conteúdo
	 */
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable("id") UUID stockItemId,
			@AuthenticationPrincipal UserPrincipal principal) {
		stockItemService.delete(stockItemId, principal);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Registra entrada, saída ou ajuste de saldo em um item avulso.
	 *
	 * @param stockItemId identificador do item
	 * @param request     dados da movimentação
	 * @param principal   usuário autenticado
	 * @return item com saldo atualizado
	 */
	@PostMapping("/{id}/movements")
	public ResponseEntity<StockItemResponse> addMovement(@PathVariable("id") UUID stockItemId,
			@Valid @RequestBody StockMovementRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(stockItemService.addMovement(stockItemId, request, principal));
	}

	/**
	 * Lista o histórico de movimentações de um item avulso.
	 *
	 * @param stockItemId identificador do item
	 * @return movimentações da mais recente para a mais antiga
	 */
	@GetMapping("/{id}/movements")
	public ResponseEntity<List<StockMovementResponse>> listMovements(@PathVariable("id") UUID stockItemId) {
		return ResponseEntity.ok(stockItemService.listMovements(stockItemId));
	}
}
