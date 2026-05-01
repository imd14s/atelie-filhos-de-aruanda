package com.atelie.ecommerce.domain.config.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de domínio para configurações de IA. Abstrai a implementação de
 * infraestrutura.
 */
public class AiConfig {
	private UUID id;
	private String nomeIa;
	private String prePrompt;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public AiConfig() {
	}

	public AiConfig(UUID id, String nomeIa, String prePrompt, LocalDateTime createdAt, LocalDateTime updatedAt) {
		this.id = id;
		this.nomeIa = nomeIa;
		this.prePrompt = prePrompt;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getNomeIa() {
		return nomeIa;
	}

	public void setNomeIa(String nomeIa) {
		this.nomeIa = nomeIa;
	}

	public String getPrePrompt() {
		return prePrompt;
	}

	public void setPrePrompt(String prePrompt) {
		this.prePrompt = prePrompt;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}

	public static AiConfigBuilder builder() {
		return new AiConfigBuilder();
	}

	public static class AiConfigBuilder {
		private UUID id;
		private String nomeIa;
		private String prePrompt;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public AiConfigBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public AiConfigBuilder nomeIa(String nomeIa) {
			this.nomeIa = nomeIa;
			return this;
		}

		public AiConfigBuilder prePrompt(String prePrompt) {
			this.prePrompt = prePrompt;
			return this;
		}

		public AiConfigBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public AiConfigBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public AiConfig build() {
			return new AiConfig(id, nomeIa, prePrompt, createdAt, updatedAt);
		}
	}
}
