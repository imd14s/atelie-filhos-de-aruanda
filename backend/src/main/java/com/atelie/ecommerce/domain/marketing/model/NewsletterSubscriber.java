package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class NewsletterSubscriber {
	private UUID id;
	private String email;
	private Boolean emailVerified;
	private String verificationToken;
	private Boolean active;
	private LocalDateTime subscribedAt;

	public NewsletterSubscriber() {
	}

	public NewsletterSubscriber(UUID id, String email, Boolean emailVerified, String verificationToken, Boolean active,
			LocalDateTime subscribedAt) {
		this.id = id;
		this.email = email;
		this.emailVerified = emailVerified;
		this.verificationToken = verificationToken;
		this.active = active;
		this.subscribedAt = subscribedAt;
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

	public Boolean getEmailVerified() {
		return emailVerified;
	}

	public void setEmailVerified(Boolean emailVerified) {
		this.emailVerified = emailVerified;
	}

	public String getVerificationToken() {
		return verificationToken;
	}

	public void setVerificationToken(String verificationToken) {
		this.verificationToken = verificationToken;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
	}

	public LocalDateTime getSubscribedAt() {
		return subscribedAt;
	}

	public void setSubscribedAt(LocalDateTime subscribedAt) {
		this.subscribedAt = subscribedAt;
	}

	public static NewsletterSubscriberBuilder builder() {
		return new NewsletterSubscriberBuilder();
	}

	public static class NewsletterSubscriberBuilder {
		private UUID id;
		private String email;
		private Boolean emailVerified;
		private String verificationToken;
		private Boolean active;
		private LocalDateTime subscribedAt;

		public NewsletterSubscriberBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public NewsletterSubscriberBuilder email(String email) {
			this.email = email;
			return this;
		}

		public NewsletterSubscriberBuilder emailVerified(Boolean emailVerified) {
			this.emailVerified = emailVerified;
			return this;
		}

		public NewsletterSubscriberBuilder verificationToken(String verificationToken) {
			this.verificationToken = verificationToken;
			return this;
		}

		public NewsletterSubscriberBuilder active(Boolean active) {
			this.active = active;
			return this;
		}

		public NewsletterSubscriberBuilder subscribedAt(LocalDateTime subscribedAt) {
			this.subscribedAt = subscribedAt;
			return this;
		}

		public NewsletterSubscriber build() {
			return new NewsletterSubscriber(id, email, emailVerified, verificationToken, active, subscribedAt);
		}
	}
}
