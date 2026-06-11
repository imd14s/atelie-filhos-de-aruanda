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
	private String provider;
	private String projectId;
	private String location;
	private String model;
	private String serviceAccountJsonEnc;
	private String blogPrePrompt;
	private String coverPrePrompt;
	private String imageModel;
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

	public String getServiceAccountJsonEnc() {
		return serviceAccountJsonEnc;
	}

	public void setServiceAccountJsonEnc(String serviceAccountJsonEnc) {
		this.serviceAccountJsonEnc = serviceAccountJsonEnc;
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
		private String provider;
		private String projectId;
		private String location;
		private String model;
		private String serviceAccountJsonEnc;
		private String blogPrePrompt;
		private String coverPrePrompt;
		private String imageModel;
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

		public AiConfigBuilder provider(String provider) {
			this.provider = provider;
			return this;
		}

		public AiConfigBuilder projectId(String projectId) {
			this.projectId = projectId;
			return this;
		}

		public AiConfigBuilder location(String location) {
			this.location = location;
			return this;
		}

		public AiConfigBuilder model(String model) {
			this.model = model;
			return this;
		}

		public AiConfigBuilder serviceAccountJsonEnc(String serviceAccountJsonEnc) {
			this.serviceAccountJsonEnc = serviceAccountJsonEnc;
			return this;
		}

		public AiConfigBuilder blogPrePrompt(String blogPrePrompt) {
			this.blogPrePrompt = blogPrePrompt;
			return this;
		}

		public AiConfigBuilder coverPrePrompt(String coverPrePrompt) {
			this.coverPrePrompt = coverPrePrompt;
			return this;
		}

		public AiConfigBuilder imageModel(String imageModel) {
			this.imageModel = imageModel;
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
			AiConfig config = new AiConfig(id, nomeIa, prePrompt, createdAt, updatedAt);
			config.setProvider(provider);
			config.setProjectId(projectId);
			config.setLocation(location);
			config.setModel(model);
			config.setServiceAccountJsonEnc(serviceAccountJsonEnc);
			config.setBlogPrePrompt(blogPrePrompt);
			config.setCoverPrePrompt(coverPrePrompt);
			config.setImageModel(imageModel);
			return config;
		}
	}
}
