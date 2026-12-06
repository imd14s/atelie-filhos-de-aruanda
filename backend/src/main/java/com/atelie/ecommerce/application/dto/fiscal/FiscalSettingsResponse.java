package com.atelie.ecommerce.application.dto.fiscal;

import java.util.List;

/**
 * Configuração da NF-e exibida no painel. O certificado nunca é devolvido;
 * apenas se existe, o titular e a validade.
 *
 * @param automaticEmission      emissão automática ligada
 * @param environment            ambiente
 * @param invoiceSeries          série
 * @param nextInvoiceNumber      próximo número
 * @param legalName              razão social
 * @param tradeName              nome fantasia
 * @param companyDocument        CNPJ
 * @param stateRegistration      inscrição estadual
 * @param address                endereço do emitente
 * @param phone                  telefone
 * @param defaultNcm             NCM padrão
 * @param operationNature        natureza da operação
 * @param additionalInfo         informações complementares
 * @param certificateConfigured  certificado enviado
 * @param certificateHolder      titular do certificado
 * @param certificateExpiresAt   validade do certificado (ISO-8601)
 * @param ready                  pronta para emitir
 * @param missing                pendências para emitir
 */
public record FiscalSettingsResponse(boolean automaticEmission, String environment, int invoiceSeries,
		long nextInvoiceNumber, String legalName, String tradeName, String companyDocument, String stateRegistration,
		FiscalAddressPayload address, String phone, String defaultNcm, String operationNature, String additionalInfo,
		boolean certificateConfigured, String certificateHolder, String certificateExpiresAt, boolean ready,
		List<MissingFiscalFieldResponse> missing) {
}
