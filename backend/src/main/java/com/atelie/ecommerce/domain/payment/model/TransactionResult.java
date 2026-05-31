package com.atelie.ecommerce.domain.payment.model;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Modelo de domínio para o resultado de uma transação de pagamento. Encapsula o
 * status e detalhes específicos do provedor de forma padronizada.
 */
public class TransactionResult {
	private final String externalId;
	private final String externalReference;
	private final String status;
	private final String statusDetail;
	private final String paymentMethodId;
	private final BigDecimal amount;
	private final BigDecimal paidAmount;
	private final Integer installments;
	private final String qrCode;
	private final String qrCodeBase64;
	private final String ticketUrl;
	private final boolean error;
	private final String errorMessage;
	private final boolean sandbox;
	private final Map<String, Object> rawPayload;

	public String getExternalId() { return externalId; }
	public String getExternalReference() { return externalReference; }
	public String getStatus() { return status; }
	public String getStatusDetail() { return statusDetail; }
	public String getPaymentMethodId() { return paymentMethodId; }
	public BigDecimal getAmount() { return amount; }
	public BigDecimal getPaidAmount() { return paidAmount; }
	public Integer getInstallments() { return installments; }
	public String getQrCode() { return qrCode; }
	public String getQrCodeBase64() { return qrCodeBase64; }
	public String getTicketUrl() { return ticketUrl; }
	public boolean isError() { return error; }
	public String getErrorMessage() { return errorMessage; }
	public boolean isSandbox() { return sandbox; }
	public Map<String, Object> getRawPayload() { return rawPayload; }

	public TransactionResult(String externalId, String externalReference, String status, String statusDetail, String paymentMethodId, BigDecimal amount, BigDecimal paidAmount, Integer installments, String qrCode, String qrCodeBase64, String ticketUrl, boolean error, String errorMessage, boolean sandbox, Map<String, Object> rawPayload) {
		this.externalId = externalId; this.externalReference = externalReference; this.status = status; this.statusDetail = statusDetail; this.paymentMethodId = paymentMethodId; this.amount = amount; this.paidAmount = paidAmount; this.installments = installments; this.qrCode = qrCode; this.qrCodeBase64 = qrCodeBase64; this.ticketUrl = ticketUrl; this.error = error; this.errorMessage = errorMessage; this.sandbox = sandbox; this.rawPayload = rawPayload;
	}

	public static TransactionResultBuilder builder() { return new TransactionResultBuilder(); }

	public static class TransactionResultBuilder {
		private String externalId; private String externalReference; private String status; private String statusDetail; private String paymentMethodId; private BigDecimal amount; private BigDecimal paidAmount; private Integer installments; private String qrCode; private String qrCodeBase64; private String ticketUrl; private boolean error; private String errorMessage; private boolean sandbox; private Map<String, Object> rawPayload;

		public TransactionResultBuilder externalId(String externalId) { this.externalId = externalId; return this; }
		public TransactionResultBuilder externalReference(String externalReference) { this.externalReference = externalReference; return this; }
		public TransactionResultBuilder status(String status) { this.status = status; return this; }
		public TransactionResultBuilder statusDetail(String statusDetail) { this.statusDetail = statusDetail; return this; }
		public TransactionResultBuilder paymentMethodId(String paymentMethodId) { this.paymentMethodId = paymentMethodId; return this; }
		public TransactionResultBuilder amount(BigDecimal amount) { this.amount = amount; return this; }
		public TransactionResultBuilder paidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; return this; }
		public TransactionResultBuilder installments(Integer installments) { this.installments = installments; return this; }
		public TransactionResultBuilder qrCode(String qrCode) { this.qrCode = qrCode; return this; }
		public TransactionResultBuilder qrCodeBase64(String qrCodeBase64) { this.qrCodeBase64 = qrCodeBase64; return this; }
		public TransactionResultBuilder ticketUrl(String ticketUrl) { this.ticketUrl = ticketUrl; return this; }
		public TransactionResultBuilder error(boolean error) { this.error = error; return this; }
		public TransactionResultBuilder errorMessage(String errorMessage) { this.errorMessage = errorMessage; return this; }
		public TransactionResultBuilder sandbox(boolean sandbox) { this.sandbox = sandbox; return this; }
		public TransactionResultBuilder rawPayload(Map<String, Object> rawPayload) { this.rawPayload = rawPayload; return this; }

		public TransactionResult build() {
			return new TransactionResult(externalId, externalReference, status, statusDetail, paymentMethodId, amount, paidAmount, installments, qrCode, qrCodeBase64, ticketUrl, error, errorMessage, sandbox, rawPayload);
		}
	}
}
