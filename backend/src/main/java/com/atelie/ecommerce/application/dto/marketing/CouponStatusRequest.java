package com.atelie.ecommerce.application.dto.marketing;

import lombok.Getter;
import lombok.Setter;

import jakarta.validation.constraints.NotNull;

/**
 * DTO para atualização de status de cupom (ativo/inativo). Erradica o uso de
 * Map genérico nos endpoints de marketing do Ateliê.
 */
@Getter
@Setter
public class CouponStatusRequest {
	@NotNull(message = "O status 'active' é obrigatório")
	private Boolean active;
}
