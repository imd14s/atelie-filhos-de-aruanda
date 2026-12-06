package com.atelie.ecommerce.application.dto.fiscal;

import java.math.BigDecimal;

/**
 * Nota fiscal emitida (ou tentativa).
 *
 * @param id                identificador
 * @param sourceType        ORDER ou MANUAL_SALE
 * @param sourceId          pedido ou venda manual
 * @param sourceLabel       descrição da venda
 * @param environment       ambiente
 * @param invoiceSeries     série
 * @param invoiceNumber     número
 * @param accessKey         chave de acesso
 * @param protocolNumber    protocolo de autorização
 * @param status            PROCESSING, AUTHORIZED, REJECTED, FAILED ou CANCELED
 * @param statusCode        código da Sefaz
 * @param statusMessage     mensagem da Sefaz
 * @param recipientName     destinatário
 * @param recipientDocument CPF/CNPJ do destinatário
 * @param totalAmount       valor total
 * @param issuedAt          emissão (ISO-8601)
 * @param canceledAt        cancelamento (ISO-8601)
 * @param cancelReason      motivo do cancelamento
 * @param createdBy         quem emitiu
 * @param canRetry          pode ser reenviada
 */
public record FiscalInvoiceResponse(String id, String sourceType, String sourceId, String sourceLabel,
		String environment, int invoiceSeries, long invoiceNumber, String accessKey, String protocolNumber,
		String status, String statusCode, String statusMessage, String recipientName, String recipientDocument,
		BigDecimal totalAmount, String issuedAt, String canceledAt, String cancelReason, String createdBy,
		boolean canRetry) {
}
