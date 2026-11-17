package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.Optional;

import com.atelie.ecommerce.domain.marketing.model.CouponStrip;

/**
 * Porta (Port) de persistencia da faixa de cupom da loja. A faixa e uma
 * configuracao unica (singleton): existe no maximo uma linha gravada.
 */
public interface CouponStripGateway {

	/**
	 * Busca a configuracao unica da faixa de cupom.
	 *
	 * @return Faixa de cupom gravada ou {@link Optional#empty()} quando ainda
	 *         nenhuma configuracao foi salva.
	 */
	Optional<CouponStrip> findFirst();

	/**
	 * Grava a faixa de cupom, substituindo a configuracao anterior.
	 *
	 * @param couponStrip
	 *            Faixa de cupom a persistir.
	 * @return Faixa de cupom persistida.
	 */
	CouponStrip save(CouponStrip couponStrip);

	/**
	 * Remove todas as configuracoes gravadas da faixa de cupom.
	 */
	void deleteAll();
}
