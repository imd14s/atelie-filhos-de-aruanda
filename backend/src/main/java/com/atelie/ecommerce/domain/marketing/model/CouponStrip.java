package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de dominio que representa a faixa de cupom exibida no topo da loja.
 *
 * <p>A faixa e controlada pelo administrador: ele liga/desliga a exibicao e
 * escolhe qual cupom aparece na faixa animada. No maximo um cupom pode estar
 * selecionado por vez.
 */
public class CouponStrip {

	private UUID id;
	private Boolean enabled;
	private UUID couponId;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public CouponStrip() {
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public Boolean getEnabled() {
		return enabled;
	}

	public void setEnabled(Boolean enabled) {
		this.enabled = enabled;
	}

	public UUID getCouponId() {
		return couponId;
	}

	public void setCouponId(UUID couponId) {
		this.couponId = couponId;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	/**
	 * Cria o estado da faixa de cupom.
	 *
	 * @param enabled
	 *            Indica se a faixa deve ser exibida na loja.
	 * @param couponId
	 *            Id do cupom selecionado para a faixa. Pode ser {@code null}
	 *            quando a faixa esta desligada ou ainda nao tem cupom.
	 * @return Modelo de dominio da faixa de cupom.
	 */
	public static CouponStrip create(boolean enabled, UUID couponId) {
		CouponStrip couponStrip = new CouponStrip();
		couponStrip.setId(UUID.randomUUID());
		couponStrip.setEnabled(enabled);
		couponStrip.setCouponId(couponId);
		couponStrip.setCreatedAt(LocalDateTime.now());
		couponStrip.setUpdatedAt(LocalDateTime.now());
		return couponStrip;
	}
}
