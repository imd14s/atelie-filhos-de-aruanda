package com.atelie.ecommerce.api.admin;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.application.dto.finance.PricingSettingsRequest;
import com.atelie.ecommerce.application.dto.finance.PricingSettingsResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.finance.PricingSettingsService;

/**
 * Endpoints administrativos das taxas fixas da empresa usadas na precificação.
 */
@RestController
@RequestMapping("/api/admin/finance/pricing-settings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPricingSettingsController {

	private final PricingSettingsService pricingSettingsService;

	/**
	 * Lê as taxas fixas da empresa (impostos, custo do site, taxa de pagamento,
	 * perda e margem padrão).
	 *
	 * @return configuração vigente
	 */
	@GetMapping
	public ResponseEntity<PricingSettingsResponse> get() {
		return ResponseEntity.ok(pricingSettingsService.get());
	}

	/**
	 * Atualiza as taxas fixas da empresa.
	 *
	 * @param request   novos valores das taxas
	 * @param principal usuário autenticado
	 * @return configuração atualizada
	 */
	@PutMapping
	public ResponseEntity<PricingSettingsResponse> update(@Valid @RequestBody PricingSettingsRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(pricingSettingsService.update(request, principal));
	}
}
