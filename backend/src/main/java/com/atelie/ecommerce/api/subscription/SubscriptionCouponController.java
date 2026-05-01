package com.atelie.ecommerce.api.subscription;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.subscription.SubscriptionCouponService;
import com.atelie.ecommerce.application.service.subscription.SubscriptionCouponService.CouponValidationResult;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionCouponEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;

@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionCouponController {

	private final SubscriptionCouponService couponService;
	private final JpaSubscriptionRepository subscriptionRepository;

	public SubscriptionCouponController(SubscriptionCouponService couponService,
			JpaSubscriptionRepository subscriptionRepository) {
		this.couponService = couponService;
		this.subscriptionRepository = subscriptionRepository;
	}

	/**
	 * Lista todos os cupons disponíveis ou associados a uma assinatura específica.
	 *
	 * @param principal      O usuário autenticado extraído do contexto de segurança.
	 * @param subscriptionId O UUID da assinatura alvo.
	 * @return ResponseEntity contendo uma lista de objetos {@link SubscriptionCouponResponse}.
	 */
	@GetMapping("/{subscriptionId}/coupons")
	public ResponseEntity<List<SubscriptionCouponResponse>> getCoupons(@AuthenticationPrincipal UserPrincipal principal,
			@PathVariable UUID subscriptionId) {

		UUID userId = UUID.fromString(principal.getId());
		verifySubscriptionOwnership(userId, subscriptionId);

		List<SubscriptionCouponEntity> coupons = couponService.getCouponsBySubscription(subscriptionId);

		List<SubscriptionCouponResponse> response = coupons.stream()
				.map(coupon -> new SubscriptionCouponResponse(coupon.getCode(), coupon.getDiscountPercentage(), coupon.getDiscountFixed(),
						coupon.getExpiresAt(), coupon.getUsageCount(), coupon.getMaxUsageCount(), coupon.getActive(), coupon.getUsedAt()))
				.toList();

		return ResponseEntity.ok(response);
	}

	/**
	 * Valida a aplicabilidade de um cupom de desconto a uma assinatura.
	 *
	 * @param principal      O usuário autenticado extraído do contexto de segurança.
	 * @param subscriptionId O UUID da assinatura.
	 * @param request        DTO contendo o código do cupom a ser validado.
	 * @return ResponseEntity contendo o resultado da validação {@link CouponValidationResponse}.
	 */
	@PostMapping("/{subscriptionId}/coupons/validate")
	public ResponseEntity<CouponValidationResponse> validateCoupon(@AuthenticationPrincipal UserPrincipal principal,
			@PathVariable UUID subscriptionId, @RequestBody ValidateCouponRequest request) {

		UUID userId = UUID.fromString(principal.getId());
		verifySubscriptionOwnership(userId, subscriptionId);

		CouponValidationResult result = couponService.validateCoupon(request.code(), subscriptionId);

		return ResponseEntity.ok(new CouponValidationResponse(result.valid(), result.message(),
				result.discountPercentage(), result.discountFixed()));
	}

	/**
	 * Aplica e consome um cupom de desconto em uma assinatura específica.
	 *
	 * @param principal      O usuário autenticado extraído do contexto de segurança.
	 * @param subscriptionId O UUID da assinatura.
	 * @param code           O código do cupom a ser utilizado.
	 * @return ResponseEntity contendo o status da operação {@link UseCouponResponse}.
	 */
	@PostMapping("/{subscriptionId}/coupons/{code}/use")
	public ResponseEntity<UseCouponResponse> useCoupon(@AuthenticationPrincipal UserPrincipal principal,
			@PathVariable UUID subscriptionId, @PathVariable String code) {

		UUID userId = UUID.fromString(principal.getId());
		verifySubscriptionOwnership(userId, subscriptionId);

		boolean success = couponService.useCoupon(code, subscriptionId);

		if (success) {
			return ResponseEntity.ok(new UseCouponResponse(true, "Cupom utilizado com sucesso"));
		} else {
			return ResponseEntity.badRequest().body(new UseCouponResponse(false, "Falha ao utilizar cupom"));
		}
	}

	private void verifySubscriptionOwnership(UUID userId, UUID subscriptionId) {
		var subscription = subscriptionRepository.findById(subscriptionId)
				.orElseThrow(() -> new NotFoundException("Assinatura não encontrada"));

		if (!subscription.getUser().getId().equals(userId)) {
			throw new ForbiddenException("Acesso não autorizado a esta assinatura");
		}
	}

	public record ValidateCouponRequest(String code) {
	}

	public record CouponValidationResponse(boolean valid, String message, java.math.BigDecimal discountPercentage,
			java.math.BigDecimal discountFixed) {
	}

	public record UseCouponResponse(boolean success, String message) {
	}

	public record SubscriptionCouponResponse(String code, java.math.BigDecimal discountPercentage,
			java.math.BigDecimal discountFixed, java.time.LocalDateTime expiresAt, Integer usageCount,
			Integer maxUsageCount, Boolean active, java.time.LocalDateTime usedAt) {
	}
}
