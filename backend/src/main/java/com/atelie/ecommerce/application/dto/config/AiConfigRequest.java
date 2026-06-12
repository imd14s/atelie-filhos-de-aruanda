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

	/** Provedor: "vertex" ou "aistudio". */
	private String provider;
	private String projectId;
	private String location;
	private String model;

	/**
	 * Service Account JSON em texto puro — enviado APENAS quando o admin define ou
	 * rotaciona a credencial. Em branco/nulo, o backend preserva o já salvo. Nunca
	 * é devolvido em respostas.
	 */
	private String serviceAccountJson;

	/** Pré-prompt que orienta a escrita do título + artigo do blog. */
	private String blogPrePrompt;
	/** Pré-prompt/estilo para a geração da imagem de capa do artigo. */
	private String coverPrePrompt;
	/** Modelo de geração de imagem (ex.: imagen-3.0-generate-002). */
	private String imageModel;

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

	public String getProvider() {
		return provider;
	}

	public void setProvider(String provider) {
		this.provider = provider;
	}

	public String getProjectId() {
		return projectId;
	}

	public void setProjectId(String projectId) {
		this.projectId = projectId;
	}

	public String getLocation() {
		return location;
	}

	public void setLocation(String location) {
		this.location = location;
	}

	public String getModel() {
		return model;
	}

	public void setModel(String model) {
		this.model = model;
	}

	public String getServiceAccountJson() {
		return serviceAccountJson;
	}

	public void setServiceAccountJson(String serviceAccountJson) {
		this.serviceAccountJson = serviceAccountJson;
	}

	public String getBlogPrePrompt() {
		return blogPrePrompt;
	}

	public void setBlogPrePrompt(String blogPrePrompt) {
		this.blogPrePrompt = blogPrePrompt;
	}

	public String getCoverPrePrompt() {
		return coverPrePrompt;
	}

	public void setCoverPrePrompt(String coverPrePrompt) {
		this.coverPrePrompt = coverPrePrompt;
	}

	public String getImageModel() {
		return imageModel;
	}

	public void setImageModel(String imageModel) {
		this.imageModel = imageModel;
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
