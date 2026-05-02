package com.atelie.ecommerce.application.dto.marketing;

import jakarta.validation.constraints.NotNull;

/**
 * DTO para atualização de status de cupom (ativo/inativo). Erradica o uso de
 * Map genérico nos endpoints de marketing do Ateliê.
 */
public class CouponStatusRequest {
	@NotNull(message = "O status 'active' é obrigatório")
	private Boolean active;

	public CouponStatusRequest() {
	}

	public CouponStatusRequest(Boolean active) {
		this.active = active;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
	}
}
