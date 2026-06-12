package com.atelie.ecommerce.application.dto.config;

import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

public class AiConfigResponse {
	@JsonProperty("id")
	private UUID id;
	private String nomeIa;
	private String prePrompt;
	private String provider;
	private String projectId;
	private String location;
	private String model;
	/** true quando há um Service Account configurado (o segredo em si nunca é exposto). */
	private boolean serviceAccountConfigured;
	private String blogPrePrompt;
	private String coverPrePrompt;
	private String imageModel;
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

	public AiConfigResponse() {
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

	public boolean isServiceAccountConfigured() {
		return serviceAccountConfigured;
	}

	public void setServiceAccountConfigured(boolean serviceAccountConfigured) {
		this.serviceAccountConfigured = serviceAccountConfigured;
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

	public AiConfigResponse(UUID id, String nomeIa, String prePrompt, LocalDateTime createdAt,
			LocalDateTime updatedAt) {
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

	public static AiConfigResponseBuilder builder() {
		return new AiConfigResponseBuilder();
	}

	public static class AiConfigResponseBuilder {
		private UUID id;
		private String nomeIa;
		private String prePrompt;
		private LocalDateTime createdAt;
		private LocalDateTime updatedAt;

		public AiConfigResponseBuilder id(UUID id) {
			this.id = id;
			return this;
		}

		public AiConfigResponseBuilder nomeIa(String nomeIa) {
			this.nomeIa = nomeIa;
			return this;
		}

		public AiConfigResponseBuilder prePrompt(String prePrompt) {
			this.prePrompt = prePrompt;
			return this;
		}

		public AiConfigResponseBuilder createdAt(LocalDateTime createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public AiConfigResponseBuilder updatedAt(LocalDateTime updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public AiConfigResponse build() {
			return new AiConfigResponse(id, nomeIa, prePrompt, createdAt, updatedAt);
		}
	}
}
