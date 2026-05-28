package com.atelie.ecommerce.application.dto.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para representação segura e profissional de cartões salvos do cliente.
 * Padronizado em CamelCase para integração com o Ateliê.
 */
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CardResponse {

@JsonProperty("id")
private String identifier;
	private String lastFourDigits;
	private String issuerName;
	private String paymentMethodId;
	private String thumbnail;
	private Integer expirationMonth;
	private Integer expirationYear;

	// Campo para erros controlados (ex: validação do MP)
	private boolean error;
	private String message;
}
