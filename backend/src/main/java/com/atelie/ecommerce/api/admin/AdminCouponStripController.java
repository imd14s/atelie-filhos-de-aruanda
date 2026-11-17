package com.atelie.ecommerce.api.admin;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.marketing.mapper.CouponStripMapper;
import com.atelie.ecommerce.application.dto.marketing.CouponStripResponse;
import com.atelie.ecommerce.application.dto.marketing.UpdateCouponStripRequest;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.marketing.CouponStripService;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.CouponStrip;

/**
 * Controller administrativo da faixa de cupom da loja. Permite ao admin
 * ligar/desligar a faixa e escolher o cupom exibido na vitrine.
 */
@RestController
@RequestMapping("/api/admin/marketing/coupon-strip")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCouponStripController {

	private final CouponStripService couponStripService;
	private final CouponService couponService;
	private final CouponStripMapper couponStripMapper;

	/**
	 * Lista o estado da faixa de cupom usado pelo painel administrativo.
	 *
	 * @return Estado da faixa e cupom selecionado.
	 */
	@GetMapping
	public ResponseEntity<CouponStripResponse> getStrip() {
		return ResponseEntity.ok(buildResponse(couponStripService.getStrip()));
	}

	/**
	 * Salva o estado da faixa de cupom. Desligar a faixa limpa a selecao do
	 * cupom; {@code couponId} nulo tambem limpa a selecao.
	 *
	 * @param request
	 *            Novo estado da faixa.
	 * @return Estado gravado da faixa.
	 */
	@PutMapping
	public ResponseEntity<CouponStripResponse> updateStrip(@Valid @RequestBody UpdateCouponStripRequest request) {
		CouponStrip couponStrip = couponStripService.updateStrip(Boolean.TRUE.equals(request.enabled()),
				request.couponId());
		return ResponseEntity.ok(buildResponse(couponStrip));
	}

	private CouponStripResponse buildResponse(CouponStrip couponStrip) {
		Coupon coupon = resolveCoupon(couponStrip.getCouponId());
		return couponStripMapper.toResponse(couponStrip, coupon);
	}

	private Coupon resolveCoupon(UUID couponId) {
		if (couponId == null) {
			return null;
		}
		return couponService.findById(couponId).orElse(null);
	}
}
