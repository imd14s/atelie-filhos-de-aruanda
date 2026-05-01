package com.atelie.ecommerce.api.affiliate;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.atelie.ecommerce.api.affiliate.mapper.AffiliateMapper;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateDTO;
import com.atelie.ecommerce.application.dto.affiliate.AffiliateRequest;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.application.service.affiliate.AffiliateService;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Controller público para operações de Affiliate. Responsável por permitir que
 * customers solicitem virar affiliates e validar cupons.
 */
@RestController
@RequestMapping("/api/affiliate")
@RequiredArgsConstructor
@Tag(name = "Affiliate Public", description = "Endpoints públicos para adesão e validação de cupons")
public class AffiliatePublicController {

	private final AffiliateService affiliateService;
	private final AffiliateCouponService affiliateCouponService;
	private final AffiliateMapper affiliateMapper;

	/**
	 * Processa uma nova solicitação de adesão ao programa de criadores.
	 *
	 * @param request DTO contendo os dados da solicitação (nome, email, documento, etc).
	 * @return ResponseEntity contendo o objeto {@link AffiliateDTO} do criador criado com status PENDING.
	 */
	@PostMapping("/apply")
	@Operation(summary = "Solicitar adesão ao programa de criadores")
	public ResponseEntity<AffiliateDTO> applyForAffiliate(@Valid @RequestBody AffiliateRequest request) {
		Affiliate affiliate = affiliateMapper.toEntity(request);
		Affiliate created = affiliateService.create(affiliate);
		return ResponseEntity.status(HttpStatus.CREATED).body(affiliateMapper.toDTO(created));
	}

	/**
	 * Valida se um código de afiliado é válido e pertence a um criador ativo.
	 *
	 * @param code O código do afiliado a ser validado.
	 * @return ResponseEntity com status 200 (OK) se válido, ou 404 (Not Found) se inexistente.
	 */
	@GetMapping("/{code}/validate")
	@Operation(summary = "Validar a existência de um cupom de criador")
	public ResponseEntity<Void> validateCoupon(@PathVariable String code) {
		// A lógica de validação de cupons em si reside no CouponService.
		// Este endpoint serve apenas para confirmar se o código pertence a um criador ativo.
		affiliateService.findByCode(code);
		return ResponseEntity.ok().build();
	}
}
