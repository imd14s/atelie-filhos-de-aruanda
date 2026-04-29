package com.atelie.ecommerce.application.dto.shipping;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para representação profissional de uma opção de frete. Padronizado em
 * CamelCase para integração com o Ateliê.
 */
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShippingOptionResponse {

@JsonProperty("id")
private String identifier;
	private String title;
	private BigDecimal price;
	private Integer deliveryTime;
	private boolean freeShipping;
	private String providerCode;
}
