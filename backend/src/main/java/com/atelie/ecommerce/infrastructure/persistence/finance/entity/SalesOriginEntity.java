package com.atelie.ecommerce.infrastructure.persistence.finance.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Entidade JPA de origem de venda/despesa.
 */
@Entity
@Table(name = "sales_origins")
public class SalesOriginEntity {

	@Id
	@Column(name = "id")
	private UUID originId;

	@Column(name = "name", nullable = false, unique = true, length = 60)
	private String name;

	@Column(name = "active", nullable = false)
	private Boolean active = true;

	/** Canal de venda com taxas ligado à origem (opcional). */
	@Column(name = "channel_id")
	private UUID channelId;

	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	/**
	 * Preenche identificador e datas antes da primeira gravação.
	 */
	@PrePersist
	protected void onCreate() {
		LocalDateTime currentTime = LocalDateTime.now();
		if (originId == null) {
			originId = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = currentTime;
		}
		updatedAt = currentTime;
		if (active == null) {
			active = true;
		}
	}

	/**
	 * Atualiza a data de modificação antes de cada gravação.
	 */
	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}

	public UUID getOriginId() {
		return originId;
	}

	public void setOriginId(UUID originId) {
		this.originId = originId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public Boolean getActive() {
		return active;
	}

	public void setActive(Boolean active) {
		this.active = active;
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

	/**
	 * Lê o canal de venda ligado.
	 *
	 * @return canal ou nulo
	 */
	public UUID getChannelId() {
		return channelId;
	}

	/**
	 * Define o canal de venda ligado.
	 *
	 * @param channelId canal ou nulo
	 */
	public void setChannelId(UUID channelId) {
		this.channelId = channelId;
	}
}
