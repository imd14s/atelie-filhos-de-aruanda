package com.atelie.ecommerce.application.dto.config;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

import com.fasterxml.jackson.annotation.JsonProperty;

/** DTO para criação ou atualização de configurações de IA. */
public class AiConfigRequest {
	@JsonProperty("id")
	private UUID id;

	@NotBlank(message = "O nome da IA é obrigatório")
	private String nomeIa;

	private String prePrompt;

	public AiConfigRequest() {
	}

	public AiConfigRequest(UUID id, String nomeIa, String prePrompt) {
		this.id = id;
		this.nomeIa = nomeIa;
		this.prePrompt = prePrompt;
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

	public static AiConfigRequestBuilder builder() {
		return new AiConfigRequestBuilder();
	}

	public static class AiConfigRequestBuilder {
		private UUID id;
		private String nomeIa;
		private String prePrompt;

		public AiConfigRequestBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public AiConfigRequestBuilder nomeIa(String nomeIa) {
			this.nomeIa = nomeIa;
			return this;
		}

		public AiConfigRequestBuilder prePrompt(String prePrompt) {
			this.prePrompt = prePrompt;
			return this;
		}

		public AiConfigRequest build() {
			return new AiConfigRequest(id, nomeIa, prePrompt);
		}
	}
}
