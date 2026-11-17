package com.atelie.ecommerce.api.marketing.mapper;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.marketing.CouponStripCouponResponse;
import com.atelie.ecommerce.application.dto.marketing.CouponStripResponse;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.CouponStrip;

/**
 * Mapper da faixa de cupom. Traduz o modelo de dominio para a resposta da API,
 * omitindo o cupom quando a faixa esta desligada ou nao possui selecao.
 */
@Component
public class CouponStripMapper {

	/**
	 * Converte o estado da faixa de cupom na resposta da API.
	 *
	 * @param couponStrip
	 *            Configuracao da faixa no dominio.
	 * @param coupon
	 *            Cupom selecionado para a faixa, quando houver.
	 * @return Resposta com o estado da faixa e o cupom em exibicao.
	 */
	public CouponStripResponse toResponse(CouponStrip couponStrip, Coupon coupon) {
		boolean enabled = couponStrip != null && Boolean.TRUE.equals(couponStrip.getEnabled());
		if (!enabled || coupon == null) {
			return new CouponStripResponse(enabled, null);
		}
		return new CouponStripResponse(true, toCouponResponse(coupon));
	}

	/**
	 * Converte o cupom selecionado nos dados de exibicao da faixa.
	 *
	 * @param coupon
	 *            Cupom de dominio.
	 * @return Dados de exibicao do cupom.
	 */
	public CouponStripCouponResponse toCouponResponse(Coupon coupon) {
		if (coupon == null) {
			return null;
		}
		return new CouponStripCouponResponse(coupon.getId(), coupon.getCode(),
				coupon.getType() != null ? coupon.getType().name() : "FIXED", coupon.getValue(),
				coupon.getMinPurchaseValue(), coupon.getEndDate());
	}
}
