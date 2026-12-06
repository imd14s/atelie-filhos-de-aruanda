package com.atelie.ecommerce.domain.fiscal.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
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
	 * Indica se a nota pode ser reenviada à Sefaz (rejeitada ou com falha de
	 * comunicação).
	 *
	 * @return {@code true} quando o reenvio é permitido
	 */
	public boolean canRetry() {
		return status == FiscalInvoiceStatus.REJECTED || status == FiscalInvoiceStatus.FAILED;
	}
}
