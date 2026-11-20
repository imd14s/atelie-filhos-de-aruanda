package com.atelie.ecommerce.infrastructure.persistence.promotion;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Entidade JPA da tabela {@code promotion_items}: uma variante escolhida para
 * um carrossel de promoção, com sua posição de exibição.
 */
@Entity
@Table(name = "promotion_items", uniqueConstraints = @UniqueConstraint(
		name = "uq_promotion_item_variant", columnNames = { "promotion_id", "variant_id" }))
public class PromotionItemEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(name = "promotion_id", nullable = false)
	private UUID promotionId;

	@Column(name = "variant_id", nullable = false)
	private UUID variantId;

	@Column(name = "position", nullable = false)
	private Integer position;

	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	/**
	 * Cria uma entidade vazia para o JPA.
	 */
	public PromotionItemEntity() {
	}

	/**
	 * Gera o identificador e a data antes da primeira gravação.
	 */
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

	public UUID getPromotionId() {
		return promotionId;
	}

	public void setPromotionId(UUID promotionId) {
		this.promotionId = promotionId;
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
