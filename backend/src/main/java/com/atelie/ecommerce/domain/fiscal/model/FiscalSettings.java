package com.atelie.ecommerce.domain.fiscal.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Configuração única de emissão de NF-e da loja (emitente MEI).
 *
 * @param id                    identificador da configuração
 * @param automaticEmission     emitir automaticamente ao aprovar o pagamento
 * @param environment           ambiente da Sefaz (homologação/produção)
 * @param invoiceSeries         série da NF-e
 * @param nextInvoiceNumber     próximo número a ser usado
 * @param legalName             razão social do emitente
 * @param tradeName             nome fantasia (opcional)
 * @param companyDocument       CNPJ do emitente (14 dígitos)
 * @param stateRegistration     inscrição estadual do emitente
 * @param address               endereço do emitente
 * @param phone                 telefone do emitente (opcional)
 * @param defaultNcm            NCM padrão usado quando o produto não tiver NCM
 * @param operationNature       natureza da operação impressa na nota
 * @param additionalInfo        informações complementares padrão
 * @param certificateConfigured indica se há certificado A1 salvo
 * @param certificateHolder     titular do certificado
 * @param certificateExpiresAt  validade do certificado
 * @param updatedAt             última atualização
 */
public record FiscalSettings(UUID id, boolean automaticEmission, FiscalEnvironment environment, int invoiceSeries,
		long nextInvoiceNumber, String legalName, String tradeName, String companyDocument, String stateRegistration,
		InvoiceAddress address, String phone, String defaultNcm, String operationNature, String additionalInfo,
		boolean certificateConfigured, String certificateHolder, OffsetDateTime certificateExpiresAt,
		OffsetDateTime updatedAt) {

	/** Natureza de operação padrão para venda de mercadoria. */
	public static final String DEFAULT_OPERATION_NATURE = "Venda de mercadoria";

	/**
	 * Configuração inicial: emissão automática desligada e ambiente de
	 * homologação, para que nenhuma nota com valor fiscal seja emitida sem decisão
	 * explícita do admin.
	 *
	 * @return configuração padrão
	 */
	public static FiscalSettings defaults() {
		return new FiscalSettings(null, false, FiscalEnvironment.HOMOLOGATION, 1, 1L, null, null, null, null,
				new InvoiceAddress(null, null, null, null, null, null, null, null), null, null,
				DEFAULT_OPERATION_NATURE, null, false, null, null, null);
	}
}
