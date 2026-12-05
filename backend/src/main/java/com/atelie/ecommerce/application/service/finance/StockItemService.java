package com.atelie.ecommerce.application.service.finance;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.dto.finance.StockItemRequest;
import com.atelie.ecommerce.application.dto.finance.StockItemResponse;
import com.atelie.ecommerce.application.dto.finance.StockMovementRequest;
import com.atelie.ecommerce.application.dto.finance.StockMovementResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.domain.audit.model.AuditResource;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.finance.gateway.StockItemGateway;
import com.atelie.ecommerce.domain.finance.model.StockItem;
import com.atelie.ecommerce.domain.finance.model.StockMovement;
import com.atelie.ecommerce.domain.finance.model.StockMovementType;

/**
 * Serviço de controle de itens avulsos de estoque (fora do catálogo do site).
 */
@Service
@RequiredArgsConstructor
public class StockItemService {

	private final StockItemGateway stockItemGateway;
	private final AuditService auditService;

	/**
	 * Lista todos os itens avulsos cadastrados em ordem alfabética.
	 *
	 * @return lista de itens avulsos
	 */
	@Transactional(readOnly = true)
	public List<StockItemResponse> listAll() {
		return stockItemGateway.findAllOrderByName().stream().map(StockItemResponse::from).toList();
	}

	/**
	 * Cria um novo item avulso registrando saldo inicial quando positivo.
	 *
	 * @param request   dados do item avulso
	 * @param principal usuário autenticado
	 * @return item criado
	 */
	@Transactional
	public StockItemResponse create(StockItemRequest request, UserPrincipal principal) {
		String normalizedName = request.name().trim();
		stockItemGateway.findByNameIgnoreCase(normalizedName).ifPresent(existing -> {
			throw new ConflictException("Já existe um item avulso cadastrado com esse nome.");
		});

		BigDecimal initialQuantity = request.quantity() == null ? BigDecimal.ZERO : request.quantity();
		StockItem saved = stockItemGateway.save(new StockItem(null, normalizedName, request.unit().trim(),
				initialQuantity, request.minimumQuantity(), null, null));

		if (initialQuantity.compareTo(BigDecimal.ZERO) > 0) {
			stockItemGateway.saveMovement(new StockMovement(null, saved.id(), StockMovementType.IN, initialQuantity,
					"Saldo inicial", null, resolveAuthor(principal), null));
		}

		auditService.log(AuditAction.CREATE, AuditResource.FINANCE, saved.id().toString(),
				"Item avulso criado: " + saved.name(), principal);
		return StockItemResponse.from(saved);
	}

	/**
	 * Atualiza nome, unidade ou estoque mínimo de um item avulso sem alterar saldo.
	 *
	 * @param stockItemId identificador do item
	 * @param request     novos dados cadastrais
	 * @param principal   usuário autenticado
	 * @return item atualizado
	 */
	@Transactional
	public StockItemResponse update(UUID stockItemId, StockItemRequest request, UserPrincipal principal) {
		StockItem existing = stockItemGateway.findById(stockItemId)
				.orElseThrow(() -> new NotFoundException("Item de estoque não encontrado."));
		String normalizedName = request.name().trim();
		stockItemGateway.findByNameIgnoreCase(normalizedName).ifPresent(other -> {
			if (!other.id().equals(stockItemId)) {
				throw new ConflictException("Já existe outro item avulso cadastrado com esse nome.");
			}
		});

		StockItem updated = stockItemGateway.save(new StockItem(stockItemId, normalizedName, request.unit().trim(),
				existing.quantity(), request.minimumQuantity(), existing.createdAt(), null));
		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, updated.id().toString(),
				"Item avulso atualizado: " + updated.name(), principal);
		return StockItemResponse.from(updated);
	}

	/**
	 * Exclui um item avulso e seu histórico de movimentações.
	 *
	 * @param stockItemId identificador do item
	 * @param principal   usuário autenticado
	 */
	@Transactional
	public void delete(UUID stockItemId, UserPrincipal principal) {
		StockItem existing = stockItemGateway.findById(stockItemId)
				.orElseThrow(() -> new NotFoundException("Item de estoque não encontrado."));
		stockItemGateway.deleteById(stockItemId);
		auditService.log(AuditAction.DELETE, AuditResource.FINANCE, stockItemId.toString(),
				"Item avulso excluído: " + existing.name(), principal);
	}

	/**
	 * Registra entrada, saída ou ajuste direto de saldo para um item avulso.
	 *
	 * @param stockItemId identificador do item
	 * @param request     dados da movimentação
	 * @param principal   usuário autenticado
	 * @return item atualizado após a movimentação
	 */
	@Transactional
	public StockItemResponse addMovement(UUID stockItemId, StockMovementRequest request, UserPrincipal principal) {
		StockItem existing = stockItemGateway.findById(stockItemId)
				.orElseThrow(() -> new NotFoundException("Item de estoque não encontrado."));

		BigDecimal nextQuantity = calculateNextBalance(existing.quantity(), request.movementType(), request.quantity());

		StockItem savedItem = stockItemGateway.save(new StockItem(existing.id(), existing.name(), existing.unit(),
				nextQuantity, existing.minimumQuantity(), existing.createdAt(), null));

		stockItemGateway.saveMovement(new StockMovement(null, savedItem.id(), request.movementType(),
				request.quantity(), request.reason().trim(), request.referenceId(), resolveAuthor(principal), null));

		auditService.log(AuditAction.UPDATE, AuditResource.FINANCE, savedItem.id().toString(),
				"Movimentação de estoque avulso (" + request.movementType() + "): " + savedItem.name(), principal);
		return StockItemResponse.from(savedItem);
	}

	/**
	 * Lista o histórico de movimentações de um item avulso.
	 *
	 * @param stockItemId identificador do item
	 * @return movimentações da mais recente para a mais antiga
	 */
	@Transactional(readOnly = true)
	public List<StockMovementResponse> listMovements(UUID stockItemId) {
		stockItemGateway.findById(stockItemId)
				.orElseThrow(() -> new NotFoundException("Item de estoque não encontrado."));
		return stockItemGateway.findMovementsByItemId(stockItemId).stream().map(StockMovementResponse::from).toList();
	}

	/**
	 * Calcula o novo saldo garantindo que entradas e saídas sejam válidas.
	 *
	 * @param currentBalance saldo atual
	 * @param movementType   tipo da operação
	 * @param deltaQuantity  quantidade informada (ou saldo alvo em ADJUST)
	 * @return novo saldo calculado
	 */
	private BigDecimal calculateNextBalance(BigDecimal currentBalance, StockMovementType movementType,
			BigDecimal deltaQuantity) {
		return switch (movementType) {
			case IN -> {
				if (deltaQuantity.compareTo(BigDecimal.ZERO) <= 0) {
					throw new IllegalArgumentException("A quantidade de entrada deve ser maior que zero.");
				}
				yield currentBalance.add(deltaQuantity);
			}
			case OUT -> {
				if (deltaQuantity.compareTo(BigDecimal.ZERO) <= 0) {
					throw new IllegalArgumentException("A quantidade de saída deve ser maior que zero.");
				}
				BigDecimal nextBalance = currentBalance.subtract(deltaQuantity);
				if (nextBalance.compareTo(BigDecimal.ZERO) < 0) {
					throw new ConflictException("Saldo insuficiente no estoque avulso.");
				}
				yield nextBalance;
			}
			case ADJUST -> deltaQuantity;
		};
	}

	/**
	 * Extrai o identificador textual do usuário autenticado para trilha de auditoria.
	 *
	 * @param principal usuário autenticado ou nulo
	 * @return identificador em texto ou nulo
	 */
	private String resolveAuthor(UserPrincipal principal) {
		if (principal == null || principal.getId() == null) {
			return null;
		}
		return principal.getId().toString();
	}
}
