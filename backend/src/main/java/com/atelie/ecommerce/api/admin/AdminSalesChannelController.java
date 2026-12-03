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

import com.atelie.ecommerce.application.dto.finance.SalesChannelRequest;
import com.atelie.ecommerce.application.dto.finance.SalesChannelResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.finance.SalesChannelService;

/**
 * Endpoints administrativos dos canais de venda e das taxas praticadas em cada um.
 */
@RestController
@RequestMapping("/api/admin/finance/sales-channels")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSalesChannelController {

	private final SalesChannelService salesChannelService;

	/**
	 * Lista todos os canais de venda com as respectivas taxas.
	 *
	 * @return lista de canais
	 */
	@GetMapping
	public ResponseEntity<List<SalesChannelResponse>> listAll() {
		return ResponseEntity.ok(salesChannelService.listAll());
	}

	/**
	 * Cadastra um novo canal de venda.
	 *
	 * @param request   dados do canal e das taxas
	 * @param principal usuário autenticado
	 * @return canal criado
	 */
	@PostMapping
	public ResponseEntity<SalesChannelResponse> create(@Valid @RequestBody SalesChannelRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(salesChannelService.create(request, principal));
	}

	/**
	 * Atualiza um canal de venda e substitui a lista de suas taxas.
	 *
	 * @param channelId identificador do canal
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return canal atualizado
	 */
	@PutMapping("/{id}")
	public ResponseEntity<SalesChannelResponse> update(@PathVariable("id") UUID channelId,
			@Valid @RequestBody SalesChannelRequest request, @AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(salesChannelService.update(channelId, request, principal));
	}

	/**
	 * Remove um canal de venda e suas taxas.
	 *
	 * @param channelId identificador do canal
	 * @param principal usuário autenticado
	 * @return resposta sem conteúdo
	 */
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable("id") UUID channelId,
			@AuthenticationPrincipal UserPrincipal principal) {
		salesChannelService.delete(channelId, principal);
		return ResponseEntity.noContent().build();
	}
}
