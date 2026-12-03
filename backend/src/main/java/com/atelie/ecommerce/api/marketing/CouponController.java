package com.atelie.ecommerce.api.marketing;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.marketing.mapper.CouponMapper;
import com.atelie.ecommerce.application.dto.marketing.CouponResponseDTO;
import com.atelie.ecommerce.application.dto.marketing.CouponValidationRequest;
import com.atelie.ecommerce.application.dto.marketing.CouponValidationResponse;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;

/** Controller público para consulta entity validação de cupons. */
@Slf4j
@RestController
@RequestMapping("/api/catalog/coupons")
@RequiredArgsConstructor
public class CouponController {

	private final CouponService couponService;
	private final CouponMapper couponMapper;

	@GetMapping("/me")
	public ResponseEntity<Page<CouponResponseDTO>> getMyCoupons(@AuthenticationPrincipal UserPrincipal principal,
			Pageable pageable) {
		// Visitante anônimo (sem token) recebe apenas os cupons públicos promocionais,
		// usados pela fita global de cupom (PublicCouponBanner). Usuário autenticado
		// recebe os seus cupons (próprios + gerais ativos).
		if (principal == null) {
			return ResponseEntity.ok(couponService.getPublicCoupons(pageable).map(couponMapper::toResponse));
		}
		UUID userId = UUID.fromString(principal.getId());
		return ResponseEntity.ok(couponService.getMyCoupons(userId, pageable).map(couponMapper::toResponse));
	}

	@PostMapping("/validations")
	public ResponseEntity<CouponValidationResponse> validate(@Valid @RequestBody CouponValidationRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		// Public since guest checkout: an accountless visitor validates coupons
		// with the checkout e-mail as identity. Exclusive/affiliate coupons are
		// still rejected for null users inside the service (polite message).
		// Logged customers keep the legacy identity path (account id).
		UUID userId = (principal != null) ? UUID.fromString(principal.getId()) : null;
		CouponValidationResult result = (principal != null)
				? couponService.validate(request.code(), userId, request.total(), request.items(),
						request.paymentMethod())
				: couponService.validate(request.code(), null, request.customerEmail(), request.total(),
						request.items(), request.paymentMethod());
		return ResponseEntity
				.ok(couponMapper.toValidationResponse(result, request.total().subtract(result.discountAmount())));
	}
}
