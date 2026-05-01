package com.atelie.ecommerce.api.subscription;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationCalculateResponse;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationRequest;
import com.atelie.ecommerce.application.dto.subscription.SubscriptionCustomizationResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.subscription.SubscriptionCustomizationService;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCustomizationEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionCustomizationRepository;

@RestController
@RequestMapping("/api/subscription-customizations")
public class SubscriptionCustomizationController {

	private final SubscriptionCustomizationService customizationService;
	private final JpaSubscriptionCustomizationRepository customizationRepository;

	public SubscriptionCustomizationController(SubscriptionCustomizationService customizationService,
			JpaSubscriptionCustomizationRepository customizationRepository) {
		this.customizationService = customizationService;
		this.customizationRepository = customizationRepository;
	}

	/**
	 * Recupera os templates de personalização disponíveis para um determinado plano.
	 *
	 * @param entityId O UUID do plano de assinatura.
	 * @return ResponseEntity contendo uma lista de {@link SubscriptionCustomizationResponse}.
	 */
	@GetMapping("/{entityId}/templates")
	public ResponseEntity<List<SubscriptionCustomizationResponse>> getTemplates(@PathVariable UUID entityId) {
		return ResponseEntity.ok(customizationService.getTemplatesByPlanId(entityId));
	}

	/**
	 * Inicia o processo de personalização de um plano para o usuário autenticado.
	 *
	 * @param entityId  O UUID do plano a ser personalizado.
	 * @param request   DTO contendo as escolhas de personalização.
	 * @param principal O usuário autenticado extraído do contexto de segurança.
	 * @return ResponseEntity contendo os detalhes da personalização criada.
	 */
	@PostMapping("/{entityId}/customize")
	public ResponseEntity<SubscriptionCustomizationResponse> customize(@PathVariable UUID entityId,
			@Valid @RequestBody SubscriptionCustomizationRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		UUID userId = UUID.fromString(principal.getId());
		return ResponseEntity.ok(customizationService.customize(entityId, request, userId));
	}

	/**
	 * Calcula o valor estimado de uma personalização com base nos itens selecionados.
	 *
	 * @param templateId         O UUID do template de personalização.
	 * @param planId             O UUID do plano associado.
	 * @param selectedProductIds Lista de UUIDs dos produtos selecionados.
	 * @param frequency         A frequência de assinatura desejada.
	 * @param quantity          A quantidade desejada.
	 * @return ResponseEntity contendo o cálculo detalhado dos valores.
	 */
	@GetMapping("/customize/calculate")
	public ResponseEntity<SubscriptionCustomizationCalculateResponse> calculate(@RequestParam UUID templateId,
			@RequestParam UUID planId, @RequestParam(required = false) List<UUID> selectedProductIds,
			@RequestParam(required = false) String frequency,
			@RequestParam(required = false, defaultValue = "1") Integer quantity) {
		return ResponseEntity
				.ok(customizationService.calculate(templateId, planId, selectedProductIds, frequency, quantity));
	}

	/**
	 * Confirma e finaliza a configuração de uma personalização.
	 *
	 * @param request   DTO contendo a configuração final da personalização.
	 * @param principal O usuário autenticado extraído do contexto de segurança.
	 * @return ResponseEntity contendo a personalização confirmada.
	 */
	@PostMapping("/customize/confirm")
	public ResponseEntity<SubscriptionCustomizationResponse> confirm(
			@Valid @RequestBody SubscriptionCustomizationRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		UUID userId = UUID.fromString(principal.getId());
		return ResponseEntity.ok(customizationService.confirm(request, userId));
	}

	/**
	 * Lista todas as personalizações salvas do usuário autenticado.
	 *
	 * @param principal O usuário autenticado extraído do contexto de segurança.
	 * @return ResponseEntity contendo uma lista de personalizações do usuário.
	 */
	@GetMapping("/customizations")
	public ResponseEntity<List<SubscriptionCustomizationResponse>> getUserCustomizations(
			@AuthenticationPrincipal UserPrincipal principal) {
		UUID userId = UUID.fromString(principal.getId());
		return ResponseEntity.ok(customizationService.getUserCustomizations(userId));
	}

	/**
	 * Recupera os detalhes de uma personalização específica, com proteção IDOR.
	 *
	 * @param entityId  O UUID da personalização alvo.
	 * @param principal O usuário autenticado extraído do contexto de segurança.
	 * @return ResponseEntity contendo os detalhes da personalização.
	 */
	@GetMapping("/customizations/{entityId}")
	public ResponseEntity<SubscriptionCustomizationResponse> getCustomization(@PathVariable UUID entityId,
			@AuthenticationPrincipal UserPrincipal principal) {
		UUID userId = UUID.fromString(principal.getId());

		// IDOR Protection: Verify ownership
		SubscriptionCustomizationEntity customization = customizationRepository.findById(entityId)
				.orElseThrow(() -> new NotFoundException("Personalização não encontrada"));

		if (customization.getUser() == null || !customization.getUser().getId().equals(userId)) {
			throw new ForbiddenException("Acesso não autorizado a esta personalização");
		}

		return ResponseEntity.ok(customizationService.getCustomization(entityId, userId));
	}
}
