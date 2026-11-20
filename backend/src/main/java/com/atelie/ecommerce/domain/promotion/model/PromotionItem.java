package com.atelie.ecommerce.domain.promotion.model;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Modelo de domínio de uma variante escolhida para uma promoção. A posição
 * define a ordem de exibição dentro do carrossel da promoção.
 */
public class PromotionItem {

	private UUID id;
	private UUID promotionId;
	private UUID variantId;
	private Integer position;
	private LocalDateTime createdAt;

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

	/**
	 * Cria um item de promoção para a variante informada.
	 *
	 * @param promotionId
	 *            Id da promoção dona do item.
	 * @param variantId
	 *            Id da variante escolhida no catálogo.
	 * @param position
	 *            Posição da variante no carrossel (0 = primeira).
	 * @return Item de domínio recém-criado.
	 */
	public static PromotionItem create(UUID promotionId, UUID variantId, int position) {
		PromotionItem item = new PromotionItem();
		item.setId(UUID.randomUUID());
		item.setPromotionId(promotionId);
		item.setVariantId(variantId);
		item.setPosition(position);
		item.setCreatedAt(LocalDateTime.now());
		return item;
	}
}
