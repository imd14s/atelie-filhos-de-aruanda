package com.atelie.ecommerce.domain.fiscal.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Nota fiscal emitida (ou em tentativa de emissão) pela loja.
 *
 * @param id                identificador
 * @param sourceType        origem (pedido ou venda manual)
 * @param orderId           pedido de origem (quando houver)
 * @param manualSaleId      venda manual de origem (quando houver)
 * @param sourceReference   referência textual da origem (id) usada para
 *                          garantir uma nota por venda
 * @param environment       ambiente em que foi transmitida
 * @param invoiceSeries     série
 * @param invoiceNumber     número
 * @param accessKey         chave de acesso de 44 dígitos
 * @param protocolNumber    protocolo de autorização
 * @param status            situação atual
 * @param statusCode        código de retorno da Sefaz (cStat)
 * @param statusMessage     mensagem de retorno da Sefaz (xMotivo) ou erro
 * @param recipientName     nome do destinatário
 * @param recipientDocument CPF/CNPJ do destinatário
 * @param totalAmount       valor total da nota
 * @param authorizedXml     XML autorizado (nfeProc)
 * @param draft             dados usados na emissão (permite reenviar sem redigitar)
 * @param issuedAt          data/hora de emissão
 * @param canceledAt        data/hora do cancelamento
 * @param cancelReason      justificativa do cancelamento
 * @param createdBy         quem solicitou a emissão
 * @param createdAt         criação do registro
 * @param updatedAt         última atualização
 */
public record FiscalInvoice(UUID id, FiscalInvoiceSource sourceType, UUID orderId, UUID manualSaleId,
		String sourceReference, FiscalEnvironment environment, int invoiceSeries, long invoiceNumber,
		String accessKey, String protocolNumber, FiscalInvoiceStatus status, String statusCode, String statusMessage,
		String recipientName, String recipientDocument, BigDecimal totalAmount, String authorizedXml,
		InvoiceDraft draft,
		OffsetDateTime issuedAt, OffsetDateTime canceledAt, String cancelReason, String createdBy,
		OffsetDateTime createdAt, OffsetDateTime updatedAt) {

	/**
	 * Minutos após os quais uma nota ainda "em processamento" é considerada presa
	 * (queda do servidor ou do banco entre o envio e a gravação do resultado).
	 */
	public static final long STALE_PROCESSING_MINUTES = 15;

	/**
	 * Indica se a nota pode ser reenviada à Sefaz: rejeitada, com falha de
	 * comunicação ou presa em processamento há mais de
	 * {@link #STALE_PROCESSING_MINUTES} minutos.
	 *
	 * @return {@code true} quando o reenvio é permitido
	 */
	public boolean canRetry() {
		return canRetryAt(OffsetDateTime.now(ZoneOffset.UTC));
	}

	/**
	 * Indica se a nota pode ser reenviada no instante informado.
	 *
	 * @param reference instante de referência
	 * @return {@code true} quando o reenvio é permitido
	 */
	public boolean canRetryAt(OffsetDateTime reference) {
		if (status == FiscalInvoiceStatus.REJECTED || status == FiscalInvoiceStatus.FAILED) {
			return true;
		}
		OffsetDateTime lastChange = updatedAt != null ? updatedAt : createdAt;
		return status == FiscalInvoiceStatus.PROCESSING && lastChange != null
				&& lastChange.plusMinutes(STALE_PROCESSING_MINUTES).isBefore(reference);
	}

	/**
	 * Indica se a nota impede uma nova emissão para a mesma venda (autorizada ou
	 * em processamento recente).
	 *
	 * @return {@code true} quando bloqueia
	 */
	public boolean blocksNewEmission() {
		return status == FiscalInvoiceStatus.AUTHORIZED
				|| status == FiscalInvoiceStatus.PROCESSING && !canRetry();
	}
}
