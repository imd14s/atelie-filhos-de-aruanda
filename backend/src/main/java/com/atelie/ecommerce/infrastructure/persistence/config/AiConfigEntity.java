package com.atelie.ecommerce.infrastructure.persistence.config;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "configuracoes_ia")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiConfigEntity {

    @Id
    @Column(name = "id")
    private UUID id;

	@Column(name = "nome_ia", nullable = false)
	private String nomeIa;

	@Column(name = "pre_prompt", columnDefinition = "TEXT")
	private String prePrompt;

	/** Provedor de IA: "vertex" ou "aistudio". */
	@Column(name = "provider")
	private String provider;

	/** ID do projeto Google Cloud (Vertex). */
	@Column(name = "project_id")
	private String projectId;

	/** Região do Vertex (ex.: us-central1). */
	@Column(name = "location")
	private String location;

	/** Modelo Gemini (ex.: gemini-1.5-flash-002). */
	@Column(name = "model")
	private String model;

	/** Service Account JSON CRIPTOGRAFADO (nunca exposto ao frontend). */
	@Column(name = "service_account_json_enc", columnDefinition = "TEXT")
	private String serviceAccountJsonEnc;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@PrePersist
	protected void onCreate() {
		if (this.id == null) {
			this.id = UUID.randomUUID();
		}
		this.createdAt = LocalDateTime.now();
		this.updatedAt = LocalDateTime.now();
	}

	@PreUpdate
	protected void onUpdate() {
		this.updatedAt = LocalDateTime.now();
	}
}
