package com.atelie.ecommerce.application.service.finance;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.finance.SupplyRequest;
import com.atelie.ecommerce.application.dto.finance.SupplyResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.SupplyGateway;
import com.atelie.ecommerce.domain.finance.model.Supply;

/**
 * Serviço de gestão de insumos usados nas fichas técnicas de precificação.
 */
@Service
@RequiredArgsConstructor
public class SupplyService {

	private final SupplyGateway supplyGateway;
	private final AuditService auditService;

	/**
	 * Lista todos os insumos cadastrados em ordem alfabética.
	 *
	 * @return lista de insumos com custo unitário calculado
	 */
	@Transactional(readOnly = true)
	public List<SupplyResponse> listAll() {
		return supplyGateway.findAllOrderByName().stream().map(SupplyResponse::from).toList();
	}

	/**
	 * Cadastra um novo insumo validando duplicidade de nome.
	 *
	 * @param request   dados do insumo
	 * @param principal usuário autenticado
	 * @return insumo criado
	 */
	@Transactional
	public SupplyResponse create(SupplyRequest request, UserPrincipal principal) {
		String normalizedName = request.name().trim();
		supplyGateway.findByNameIgnoreCase(normalizedName).ifPresent(existing -> {
			throw new ConflictException("Já existe um insumo cadastrado com esse nome.");
		});
		boolean active = request.active() == null || request.active();
		Supply saved = supplyGateway.save(new Supply(null, normalizedName, request.packageQuantity(),
				request.unit().trim(), request.packagePrice(), active, null, null));
		auditService.log(AuditAction.CREATE, AuditResource.FINANCE, saved.id().toString(),
				"Insumo cadastrado: " + saved.name(), principal);
		return SupplyResponse.from(saved);
	}

	/**
	 * Atualiza os dados de um insumo existente.
	 *
	 * @param supplyId  identificador do insumo
	 * @param request   novos dados
	 * @param principal usuário autenticado
	 * @return insumo atualizado
	 */
	@Transactional
	public SupplyResponse update(UUID supplyId, SupplyRequest request, UserPrincipal principal) {
		Supply existing = supplyGateway.findById(supplyId)
				.orElseThrow(() -> new NotFoundException("Insumo não encontrado."));
		String normalizedName = request.name().trim();
		supplyGateway.findByNameIgnoreCase(normalizedName).ifPresent(other -> {
			if (!other.id().equals(supplyId)) {
				throw new ConflictException("Já existe outro insumo cadastrado com esse nome.");
			}
		});
		boolean active = request.active() == null ? existing.active() : request.active();
		Supply updated = supplyGateway.save(new Supply(supplyId, normalizedName, request.packageQuantity(),
				request.unit().trim(), request.packagePrice(), active, existing.createdAt(), null));
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, updated.id().toString(),
				"Insumo atualizado: " + updated.name(), principal);
		return SupplyResponse.from(updated);
	}

	/**
	 * Exclui um insumo quando não houver vínculo com fichas técnicas.
	 *
	 * @param supplyId  identificador do insumo
	 * @param principal usuário autenticado
	 */
	@Transactional
	public void delete(UUID supplyId, UserPrincipal principal) {
		Supply existing = supplyGateway.findById(supplyId)
				.orElseThrow(() -> new NotFoundException("Insumo não encontrado."));
		if (supplyGateway.isUsedInAnyRecipe(supplyId)) {
			throw new ConflictException("Este insumo está em uso por uma ficha de precificação.");
		}
		supplyGateway.deleteById(supplyId);
		auditService.log(AuditAction.DELETE, AuditResource.FINANCE, supplyId.toString(),
				"Insumo excluído: " + existing.name(), principal);
	}
}
