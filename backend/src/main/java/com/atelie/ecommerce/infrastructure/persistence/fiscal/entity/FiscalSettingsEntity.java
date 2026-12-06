package com.atelie.ecommerce.infrastructure.persistence.fiscal.entity;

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
 * Entidade JPA da configuração única de emissão de NF-e (linha única).
 *
 * <p>
 * O certificado A1 e a senha ficam criptografados (AES-256) nas colunas
 * {@code certificate_pfx_enc} e {@code certificate_password_enc}.
 * </p>
 */
@Getter
@Setter
@Entity
@Table(name = "fiscal_settings")
public class FiscalSettingsEntity {

	@Id
	@Column(name = "id")
	private UUID settingsId;

	@Column(name = "automatic_emission", nullable = false)
	private boolean automaticEmission;

	@Column(name = "environment", nullable = false, length = 20)
	private String environment;

	@Column(name = "invoice_series", nullable = false)
	private int invoiceSeries;

	@Column(name = "next_invoice_number", nullable = false)
	private long nextInvoiceNumber;

	@Column(name = "legal_name", length = 60)
	private String legalName;

	@Column(name = "trade_name", length = 60)
	private String tradeName;

	@Column(name = "company_document", length = 14)
	private String companyDocument;

	@Column(name = "state_registration", length = 14)
	private String stateRegistration;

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

	@Column(name = "phone", length = 14)
	private String phone;

	@Column(name = "default_ncm", length = 8)
	private String defaultNcm;

	@Column(name = "operation_nature", nullable = false, length = 60)
	private String operationNature;

	@Column(name = "additional_info", length = 2000)
	private String additionalInfo;

	@Column(name = "certificate_pfx_enc", columnDefinition = "TEXT")
	private String certificatePfxEncrypted;

	@Column(name = "certificate_password_enc", columnDefinition = "TEXT")
	private String certificatePasswordEncrypted;

	@Column(name = "certificate_holder", length = 255)
	private String certificateHolder;

	@Column(name = "certificate_expires_at")
	private OffsetDateTime certificateExpiresAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	/**
	 * Inicializa identificador, valores padrão e datas antes da inserção.
	 */
	@PrePersist
	protected void onCreate() {
		OffsetDateTime currentTime = OffsetDateTime.now(ZoneOffset.UTC);
		if (settingsId == null) {
			settingsId = UUID.randomUUID();
		}
		if (environment == null) {
			environment = "HOMOLOGATION";
		}
		if (operationNature == null) {
			operationNature = "Venda de mercadoria";
		}
		if (nextInvoiceNumber < 1) {
			nextInvoiceNumber = 1;
		}
		if (createdAt == null) {
			createdAt = currentTime;
		}
		updatedAt = currentTime;
	}

	/**
	 * Atualiza a data de modificação.
	 */
	@PreUpdate
	protected void onUpdate() {
		updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
	}
}
