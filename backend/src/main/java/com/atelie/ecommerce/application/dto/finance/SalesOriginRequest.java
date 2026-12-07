package com.atelie.ecommerce.application.dto.finance;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados de entrada para criar ou editar uma origem.
 *
 * @param name   nome do canal
 * @param active indica se a origem pode ser escolhida em novos lançamentos
 * @param channelId canal de venda com taxas ligado (opcional)
 */
public record SalesOriginRequest(
		@NotBlank(message = "O nome da origem é obrigatório") @Size(max = 60, message = "O nome deve ter até 60 caracteres") String name,
		Boolean active,
		UUID channelId) {
}
