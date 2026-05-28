package com.atelie.ecommerce.application.dto.marketing;

import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO para resposta de assinante da newsletter. Evita a exposição direta da
 * entidade NewsletterSubscriber para o dashboard do Ateliê.
 */
public class NewsletterSubscriberResponse {

	@JsonProperty("id")
	private UUID id;
	private String email;
	private boolean verified;
	private LocalDateTime subscribedAt;
	private LocalDateTime verifiedAt;

	public NewsletterSubscriberResponse() {
	}

	public NewsletterSubscriberResponse(UUID id, String email, boolean verified, LocalDateTime subscribedAt,
			LocalDateTime verifiedAt) {
		this.id = id;
		this.email = email;
		this.verified = verified;
		this.subscribedAt = subscribedAt;
		this.verifiedAt = verifiedAt;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public boolean isVerified() {
		return verified;
	}

	public void setVerified(boolean verified) {
		this.verified = verified;
	}

	public LocalDateTime getSubscribedAt() {
		return subscribedAt;
	}

	public void setSubscribedAt(LocalDateTime subscribedAt) {
		this.subscribedAt = subscribedAt;
	}

	public LocalDateTime getVerifiedAt() {
		return verifiedAt;
	}

	public void setVerifiedAt(LocalDateTime verifiedAt) {
		this.verifiedAt = verifiedAt;
	}

	public static NewsletterSubscriberResponseBuilder builder() {
		return new NewsletterSubscriberResponseBuilder();
	}

	public static class NewsletterSubscriberResponseBuilder {
		private UUID id;
		private String email;
		private boolean verified;
		private LocalDateTime subscribedAt;
		private LocalDateTime verifiedAt;

		public NewsletterSubscriberResponseBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public NewsletterSubscriberResponseBuilder email(String email) {
			this.email = email;
			return this;
		}

		public NewsletterSubscriberResponseBuilder verified(boolean verified) {
			this.verified = verified;
			return this;
		}

		public NewsletterSubscriberResponseBuilder subscribedAt(LocalDateTime subscribedAt) {
			this.subscribedAt = subscribedAt;
			return this;
		}

		public NewsletterSubscriberResponseBuilder verifiedAt(LocalDateTime verifiedAt) {
			this.verifiedAt = verifiedAt;
			return this;
		}

		public NewsletterSubscriberResponse build() {
			return new NewsletterSubscriberResponse(id, email, verified, subscribedAt, verifiedAt);
		}
	}
}
