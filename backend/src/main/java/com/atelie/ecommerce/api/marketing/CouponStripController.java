package com.atelie.ecommerce.api.marketing;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.atelie.ecommerce.api.marketing.mapper.CouponStripMapper;
import com.atelie.ecommerce.application.dto.marketing.CouponStripResponse;
import com.atelie.ecommerce.application.service.marketing.CouponStripService;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.CouponStrip;

/**
 * Controller publico da faixa de cupom da loja. Alimenta a faixa animada
 * exibida no topo de todas as paginas da vitrine.
 */
@RestController
@RequestMapping("/api/catalog/coupons")
@RequiredArgsConstructor
public class CouponStripController {

	private final CouponStripService couponStripService;
	private final CouponStripMapper couponStripMapper;

	/**
	 * Devolve o cupom em exibicao na faixa da loja. Quando a faixa esta
	 * desligada ou nao possui cupom selecionado, o cupom vem nulo.
	 *
	 * @return Estado da faixa e cupom em exibicao.
	 */
	@GetMapping("/strip")
	public ResponseEntity<CouponStripResponse> getStrip() {
		CouponStrip couponStrip = couponStripService.getStrip();
		Coupon coupon = couponStripService.findStripCoupon().orElse(null);
		return ResponseEntity.ok(couponStripMapper.toResponse(couponStrip, coupon));
	}
}
