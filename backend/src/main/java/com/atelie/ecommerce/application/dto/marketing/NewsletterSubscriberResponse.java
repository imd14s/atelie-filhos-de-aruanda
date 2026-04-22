package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para resposta de assinante da newsletter. Evita a exposição direta da
 * entidade NewsletterSubscriber para o dashboard do Ateliê.
 */
@Getter
@Builder
public class NewsletterSubscriberResponse {

@JsonProperty("id")
private UUID identifier;
	private String email;
	private boolean verified;
	private LocalDateTime subscribedAt;
	private LocalDateTime verifiedAt;
}
