package com.atelie.ecommerce.infrastructure.persistence.outdoor;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Entidade JPA da tabela {@code outdoor_banners}, que guarda os banners
 * promocionais exibidos acima do hero da Home.
 */
@Entity
@Table(name = "outdoor_banners")
public class OutdoorBannerEntity {

	@Id
	@Column(name = "id")
	private UUID id;

	@Column(name = "title", nullable = false)
	private String title;

	@Column(name = "alt_text")
	private String altText;

	@Column(name = "image_desktop_url", nullable = false)
	private String imageDesktopUrl;

	@Column(name = "image_mobile_url", nullable = false)
	private String imageMobileUrl;

	@Column(name = "link_type", nullable = false)
	private String linkType;

	@Column(name = "variant_id")
	private UUID variantId;

	@Column(name = "custom_url")
	private String customUrl;

	@Column(name = "position", nullable = false)
	private Integer position;

	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	/**
	 * Cria uma entidade vazia para o JPA.
	 */
	public OutdoorBannerEntity() {
	}

	/**
	 * Gera o identificador e as datas antes da primeira gravação.
	 */
	@PrePersist
	protected void onPrePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = LocalDateTime.now();
		}
		if (updatedAt == null) {
			updatedAt = createdAt;
		}
	}

	/**
	 * Atualiza a data de modificação a cada gravação.
	 */
	@PreUpdate
	protected void onPreUpdate() {
		updatedAt = LocalDateTime.now();
	}

	public UUID getId() {
		return id;
	}

	public void setId(UUID id) {
		this.id = id;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getAltText() {
		return altText;
	}

	public void setAltText(String altText) {
		this.altText = altText;
	}

	public String getImageDesktopUrl() {
		return imageDesktopUrl;
	}

	public void setImageDesktopUrl(String imageDesktopUrl) {
		this.imageDesktopUrl = imageDesktopUrl;
	}

	public String getImageMobileUrl() {
		return imageMobileUrl;
	}

	public void setImageMobileUrl(String imageMobileUrl) {
		this.imageMobileUrl = imageMobileUrl;
	}

	public String getLinkType() {
		return linkType;
	}

	public void setLinkType(String linkType) {
		this.linkType = linkType;
	}

	public UUID getVariantId() {
		return variantId;
	}

	public void setVariantId(UUID variantId) {
		this.variantId = variantId;
	}

	public String getCustomUrl() {
		return customUrl;
	}

	public void setCustomUrl(String customUrl) {
		this.customUrl = customUrl;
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

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(LocalDateTime updatedAt) {
		this.updatedAt = updatedAt;
	}
}
