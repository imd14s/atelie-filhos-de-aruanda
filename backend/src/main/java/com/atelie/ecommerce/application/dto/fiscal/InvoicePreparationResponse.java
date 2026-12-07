package com.atelie.ecommerce.application.dto.fiscal;

import java.util.List;

/**
 * Rascunho pré-preenchido da nota com as pendências a completar.
 *
 * @param draft            rascunho
 * @param missingFields    dados da venda que faltam
 * @param settingsMissing  pendências da configuração da loja
 * @param existingInvoices notas já emitidas/tentadas para a venda
 */
public record InvoicePreparationResponse(InvoiceDraftPayload draft, List<MissingFiscalFieldResponse> missingFields,
		List<MissingFiscalFieldResponse> settingsMissing, List<FiscalInvoiceResponse> existingInvoices) {
}
