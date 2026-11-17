package com.atelie.ecommerce.application.service.marketing;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;
import com.atelie.ecommerce.domain.marketing.gateway.CouponStripGateway;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.CouponStrip;

/**
 * Service responsavel pela faixa de cupom da loja.
 *
 * <p>Regras:
 * <ul>
 * <li>a faixa e uma configuracao unica (singleton): existe no maximo uma
 * configuracao gravada;</li>
 * <li>no maximo um cupom pode estar selecionado por vez;</li>
 * <li>desligar a faixa limpa a selecao do cupom;</li>
 * <li>o cupom selecionado precisa existir, caso contrario a operacao falha
 * com 404.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class CouponStripService {

	private final CouponStripGateway couponStripGateway;
	private final CouponGateway couponGateway;

	/**
	 * Retorna a configuracao da faixa de cupom. Quando ainda nao houve
	 * gravacao, devolve o estado padrao (faixa desligada, sem cupom).
	 *
	 * @return Configuracao da faixa de cupom.
	 */
	@Transactional(readOnly = true)
	public CouponStrip getStrip() {
		return couponStripGateway.findFirst().orElseGet(() -> CouponStrip.create(false, null));
	}

	/**
	 * Retorna o cupom exibido na faixa da loja. Nao ha cupom quando a faixa
	 * esta desligada ou quando nenhum cupom foi selecionado.
	 *
	 * @return Cupom em exibicao na faixa ou {@link Optional#empty()}.
	 */
	@Transactional(readOnly = true)
	public Optional<Coupon> findStripCoupon() {
		CouponStrip couponStrip = getStrip();
		if (!Boolean.TRUE.equals(couponStrip.getEnabled()) || couponStrip.getCouponId() == null) {
			return Optional.empty();
		}
		return couponGateway.findById(couponStrip.getCouponId());
	}

	/**
	 * Grava a configuracao da faixa de cupom, substituindo a anterior.
	 *
	 * <p>Desligar a faixa limpa a selecao do cupom. A operacao e idempotente:
	 * gravar o mesmo estado duas vezes produz o mesmo resultado.
	 *
	 * @param enabled
	 *            Indica se a faixa deve ser exibida na loja.
	 * @param couponId
	 *            Id do cupom selecionado. {@code null} limpa a selecao.
	 * @return Configuracao gravada da faixa de cupom.
	 * @throws NotFoundException
	 *             Se o cupom informado nao existir.
	 */
	@Transactional
	public CouponStrip updateStrip(boolean enabled, UUID couponId) {
		UUID selectedCouponId = enabled ? couponId : null;
		if (selectedCouponId != null && couponGateway.findById(selectedCouponId).isEmpty()) {
			throw new NotFoundException("Cupom não encontrado.");
		}

		couponStripGateway.deleteAll();
		return couponStripGateway.save(CouponStrip.create(enabled, selectedCouponId));
	}
}
