package com.atelie.ecommerce.application.dto.marketing;

import lombok.Getter;
import lombok.Setter;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO para requisição de verificação ou cancelamento de assinatura de
 * newsletter. Erradica o uso de Map genérico nos endpoints de marketing.
 */
@Getter
@Setter
public class NewsletterTokenRequest {
	@NotBlank(message = "O token é obrigatório")
	private String token;
}
