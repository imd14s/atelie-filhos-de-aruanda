package com.atelie.ecommerce.infrastructure.persistence.company.entity;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

/**
 * Entidade JPA do cadastro único da empresa (linha única).
 */
@Getter
@Setter
@Entity
@Table(name = "company_profile")
public class CompanyProfileEntity {

	@Id
	@Column(name = "id")
	private UUID profileId;

	@Column(name = "legal_name", length = 60)
	private String legalName;

	@Column(name = "trade_name", length = 60)
	private String tradeName;

	@Column(name = "company_document", length = 14)
	private String companyDocument;

	@Column(name = "state_registration", length = 14)
	private String stateRegistration;

	@Column(name = "owner_document", length = 11)
	private String ownerDocument;

	@Column(name = "street", length = 60)
	private String street;

	@Column(name = "street_number", length = 60)
	private String streetNumber;

	@Column(name = "complement", length = 60)
	private String complement;

	@Column(name = "district", length = 60)
	private String district;

	@Column(name = "city_name", length = 60)
	private String cityName;

	@Column(name = "city_ibge_code", length = 7)
	private String cityIbgeCode;

	@Column(name = "state_code", length = 2)
	private String stateCode;

	@Column(name = "zip_code", length = 8)
	private String zipCode;

	@Column(name = "contact_email", length = 120)
	private String contactEmail;

	@Column(name = "phone", length = 14)
	private String phone;

	@Column(name = "whatsapp", length = 14)
	private String whatsapp;

	@Column(name = "site_url", length = 255)
	private String siteUrl;

	@Column(name = "logo_url", length = 500)
	private String logoUrl;

	@Column(name = "instagram_url", length = 255)
	private String instagramUrl;

	@Column(name = "tiktok_url", length = 255)
	private String tiktokUrl;

	@Column(name = "youtube_url", length = 255)
	private String youtubeUrl;

	@Column(name = "marketplace_url", length = 255)
	private String marketplaceUrl;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	/**
	 * Preenche identificador e datas na criação.
	 */
	@PrePersist
	protected void onCreate() {
		OffsetDateTime currentTime = OffsetDateTime.now(ZoneOffset.UTC);
		if (profileId == null) {
			profileId = UUID.randomUUID();
		}
		createdAt = currentTime;
		updatedAt = currentTime;
	}

	/**
	 * Atualiza a data de alteração.
	 */
	@PreUpdate
	protected void onUpdate() {
		updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
	}
}
