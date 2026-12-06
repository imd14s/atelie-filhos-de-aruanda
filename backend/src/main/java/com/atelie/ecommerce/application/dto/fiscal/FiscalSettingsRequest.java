package com.atelie.ecommerce.application.dto.fiscal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Configuração da NF-e enviada pelo admin.
 *
 * @param automaticEmission emitir automaticamente quando o pedido for pago
 * @param environment       HOMOLOGATION ou PRODUCTION
 * @param invoiceSeries     série
 * @param nextInvoiceNumber próximo número
 * @param legalName         razão social
 * @param tradeName         nome fantasia
 * @param companyDocument   CNPJ
 * @param stateRegistration inscrição estadual
 * @param address           endereço do emitente
 * @param phone             telefone
 * @param defaultNcm        NCM padrão dos produtos
 * @param operationNature   natureza da operação
 * @param additionalInfo    informações complementares padrão
 */
public record FiscalSettingsRequest(boolean automaticEmission,
		@NotNull(message = "Escolha o ambiente") @Pattern(regexp = "HOMOLOGATION|PRODUCTION", message = "Ambiente inválido") String environment,
		@Min(value = 0, message = "A série deve estar entre 0 e 999") @Max(value = 999, message = "A série deve estar entre 0 e 999") int invoiceSeries,
		@Min(value = 1, message = "O próximo número deve ser maior que zero") @Max(value = 999_999_999L, message = "Número acima do limite") long nextInvoiceNumber,
		@Size(max = 60, message = "Razão social com no máximo 60 caracteres") String legalName,
		@Size(max = 60, message = "Nome fantasia com no máximo 60 caracteres") String tradeName,
		@Size(max = 20, message = "CNPJ inválido") String companyDocument,
		@Size(max = 20, message = "Inscrição estadual inválida") String stateRegistration,
		@Valid FiscalAddressPayload address, @Size(max = 20, message = "Telefone inválido") String phone,
		@Size(max = 10, message = "NCM inválido") String defaultNcm,
		@Size(max = 60, message = "Natureza da operação com no máximo 60 caracteres") String operationNature,
		@Size(max = 2000, message = "Informações complementares com no máximo 2000 caracteres") String additionalInfo) {
}
