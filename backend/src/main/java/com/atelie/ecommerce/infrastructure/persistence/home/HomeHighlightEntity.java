package com.atelie.ecommerce.infrastructure.persistence.home;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/**
 * Entidade JPA da tabela {@code home_highlights}, que guarda as variantes
 * marcadas como destaque da Home e a ordem de exibicao no carrossel.
 */
@Entity
@Table(name = "home_highlights")
public class HomeHighlightEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(name = "variant_id", nullable = false)
	private UUID variantId;

	@Column(name = "position", nullable = false)
	private Integer position;

	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	public HomeHighlightEntity() {
	}

	@PrePersist
	protected void onPrePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public UUID getVariantId() {
		return variantId;
	}

	public void setVariantId(UUID variantId) {
		this.variantId = variantId;
	}

	public Integer getPosition() {
		return position;
	}

	public void setPosition(Integer position) {
		this.position = position;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
