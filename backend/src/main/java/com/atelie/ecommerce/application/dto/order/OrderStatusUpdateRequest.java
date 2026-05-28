package com.atelie.ecommerce.application.dto.order;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

import com.atelie.ecommerce.domain.order.model.OrderStatus;

/**
 * DTO para atualização de status de pedido. Centraliza as transições de estado
 * do recurso Pedido.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatusUpdateRequest {

	@NotNull(message = "O novo status é obrigatório")
	private OrderStatus status;

	private String reason;
}
