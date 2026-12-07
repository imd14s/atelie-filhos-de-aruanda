package com.atelie.ecommerce.infrastructure.persistence.fiscal.entity;

import java.math.BigDecimal;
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
 * Entidade JPA de uma nota fiscal emitida pela loja.
 */
@Getter
@Setter
@Entity
@Table(name = "fiscal_invoices")
public class FiscalInvoiceEntity {

	@Id
	@Column(name = "id")
	private UUID invoiceId;

	@Column(name = "source_type", nullable = false, length = 20)
	private String sourceType;

	@Column(name = "order_id")
	private UUID orderId;

	@Column(name = "manual_sale_id")
	private UUID manualSaleId;

	@Column(name = "source_reference", nullable = false, length = 60)
	private String sourceReference;

	@Column(name = "environment", nullable = false, length = 20)
	private String environment;

	@Column(name = "invoice_series", nullable = false)
	private int invoiceSeries;

	@Column(name = "invoice_number", nullable = false)
	private long invoiceNumber;

	@Column(name = "access_key", length = 44)
	private String accessKey;

	@Column(name = "protocol_number", length = 20)
	private String protocolNumber;

	@Column(name = "status", nullable = false, length = 20)
	private String status;

	@Column(name = "status_code", length = 10)
	private String statusCode;

	@Column(name = "status_message", length = 1000)
	private String statusMessage;

	@Column(name = "recipient_name", length = 60)
	private String recipientName;

	@Column(name = "recipient_document", length = 14)
	private String recipientDocument;

	@Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
	private BigDecimal totalAmount;

	@Column(name = "authorized_xml", columnDefinition = "TEXT")
	private String authorizedXml;

	@Column(name = "draft_json", columnDefinition = "TEXT")
	private String draftJson;

	@Column(name = "issued_at")
	private OffsetDateTime issuedAt;

	@Column(name = "canceled_at")
	private OffsetDateTime canceledAt;

	@Column(name = "cancel_reason", length = 255)
	private String cancelReason;

	@Column(name = "created_by", length = 255)
	private String createdBy;

	@Column(name = "created_at", nullable = false, updatable = false)
	private OffsetDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private OffsetDateTime updatedAt;

	/**
	 * Inicializa identificador e datas antes da inserção.
	 */
	@PrePersist
	protected void onCreate() {
		OffsetDateTime currentTime = OffsetDateTime.now(ZoneOffset.UTC);
		if (invoiceId == null) {
			invoiceId = UUID.randomUUID();
		}
		if (totalAmount == null) {
			totalAmount = BigDecimal.ZERO;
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
