package com.atelie.ecommerce.application.dto.fiscal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Configuração da NF-e enviada pelo admin. Os dados do emitente (razão social,
 * CNPJ, IE, endereço, telefone) não fazem parte: vêm do cadastro da empresa.
 *
 * @param automaticEmission emitir automaticamente quando o pedido for pago
 * @param environment       HOMOLOGATION ou PRODUCTION
 * @param invoiceSeries     série
 * @param nextInvoiceNumber próximo número
 * @param defaultNcm        NCM padrão dos produtos
 * @param operationNature   natureza da operação
 * @param additionalInfo    informações complementares padrão
 */
public record FiscalSettingsRequest(boolean automaticEmission,
		@NotNull(message = "Escolha o ambiente") @Pattern(regexp = "HOMOLOGATION|PRODUCTION", message = "Ambiente inválido") String environment,
		@Min(value = 0, message = "A série deve estar entre 0 e 999") @Max(value = 999, message = "A série deve estar entre 0 e 999") int invoiceSeries,
		@Min(value = 1, message = "O próximo número deve ser maior que zero") @Max(value = 999_999_999L, message = "Número acima do limite") long nextInvoiceNumber,
		@Size(max = 10, message = "NCM inválido") String defaultNcm,
		@Size(max = 60, message = "Natureza da operação com no máximo 60 caracteres") String operationNature,
		@Size(max = 2000, message = "Informações complementares com no máximo 2000 caracteres") String additionalInfo) {
}
