package com.atelie.ecommerce.application.service.fiscal;

import java.util.List;

import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.MissingFiscalField;

/**
 * Resultado da preparação de uma nota: o rascunho pré-preenchido, o que falta
 * preencher e as notas já existentes para a mesma venda.
 *
 * @param draft            rascunho pré-preenchido
 * @param missingFields    dados da venda que o admin precisa completar
 * @param settingsMissing  pendências da configuração da loja
 * @param existingInvoices notas já emitidas/tentadas para a venda
 */
public record InvoicePreparation(InvoiceDraft draft, List<MissingFiscalField> missingFields,
		List<MissingFiscalField> settingsMissing, List<FiscalInvoice> existingInvoices) {
}
