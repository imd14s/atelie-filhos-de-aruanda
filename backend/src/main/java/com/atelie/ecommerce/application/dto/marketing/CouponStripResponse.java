package com.atelie.ecommerce.application.dto.marketing;

/**
 * Resposta do estado da faixa de cupom da loja.
 *
 * @param enabled
 *            Indica se a faixa esta ligada.
 * @param coupon
 *            Cupom em exibicao na faixa ou {@code null} quando a faixa esta
 *            desligada ou nao possui cupom selecionado.
 */
public record CouponStripResponse(boolean enabled, CouponStripCouponResponse coupon) {
}
