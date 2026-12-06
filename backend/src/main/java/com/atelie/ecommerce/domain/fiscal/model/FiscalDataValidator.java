package com.atelie.ecommerce.domain.fiscal.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import com.atelie.ecommerce.domain.common.validation.BrazilianDocuments;

/**
 * Regras puras que verificam se a configuração do emitente e o rascunho da nota
 * têm todos os dados obrigatórios da NF-e (MOC 7.0, Anexo I) antes de
 * transmitir à Sefaz.
 */
public final class FiscalDataValidator {


	/**
	 * Classe utilitária: não instanciável.
	 */
	private FiscalDataValidator() {
	}

	/**
	 * Lista o que falta na configuração do emitente para emitir notas.
	 *
	 * @param settings    configuração atual
	 * @param currentTime momento de referência para checar a validade do
	 *                    certificado
	 * @return lista de pendências (vazia quando pronta para emitir)
	 */
	public static List<MissingFiscalField> validateSettings(FiscalSettings settings, OffsetDateTime currentTime) {
		List<MissingFiscalField> missing = new ArrayList<>();
		if (settings == null) {
			missing.add(new MissingFiscalField("settings", "Configure os dados da nota fiscal."));
			return missing;
		}
		requireText(missing, "legalName", settings.legalName(), 2, 60, "Informe a razão social do emitente.");
		if (!isValidCnpj(settings.companyDocument())) {
			missing.add(new MissingFiscalField("companyDocument", "Informe um CNPJ válido do emitente."));
		}
		String registration = digitsOnly(settings.stateRegistration());
		if (registration.length() < 2 || registration.length() > 14) {
			missing.add(new MissingFiscalField("stateRegistration",
					"Informe a inscrição estadual do emitente (somente números)."));
		}
		validateAddress(missing, "address", settings.address());
		if (settings.invoiceSeries() < 0 || settings.invoiceSeries() > 999) {
			missing.add(new MissingFiscalField("invoiceSeries", "A série deve estar entre 0 e 999."));
		}
		if (!settings.certificateConfigured()) {
			missing.add(new MissingFiscalField("certificate", "Envie o certificado digital A1 (.pfx) e a senha."));
		} else if (settings.certificateExpiresAt() != null && currentTime != null
				&& settings.certificateExpiresAt().isBefore(currentTime)) {
			missing.add(new MissingFiscalField("certificate", "O certificado digital está vencido. Envie um novo."));
		}
		return missing;
	}

	/**
	 * Lista o que falta no rascunho da nota (cliente, endereço e itens).
	 *
	 * @param draft rascunho da nota
	 * @return lista de pendências (vazia quando a nota pode ser emitida)
	 */
	public static List<MissingFiscalField> validateDraft(InvoiceDraft draft) {
		List<MissingFiscalField> missing = new ArrayList<>();
		if (draft == null) {
			missing.add(new MissingFiscalField("draft", "Dados da nota não informados."));
			return missing;
		}
		InvoiceRecipient recipient = draft.recipient();
		if (recipient == null) {
			missing.add(new MissingFiscalField("recipient", "Informe os dados do cliente."));
		} else {
			requireText(missing, "recipient.name", recipient.name(), 2, 60, "Informe o nome completo do cliente.");
			if (!isValidCpf(recipient.document()) && !isValidCnpj(recipient.document())) {
				missing.add(new MissingFiscalField("recipient.document", "Informe um CPF ou CNPJ válido do cliente."));
			}
			validateAddress(missing, "recipient.address", recipient.address());
		}
		validateItems(missing, draft.items());
		if (draft.paymentMethod() == null) {
			missing.add(new MissingFiscalField("paymentMethod", "Informe a forma de pagamento."));
		}
		BigDecimal discount = InvoiceDraft.safeAmount(draft.discountAmount());
		BigDecimal shipping = InvoiceDraft.safeAmount(draft.shippingAmount());
		if (discount.signum() < 0 || shipping.signum() < 0) {
			missing.add(new MissingFiscalField("amounts", "Frete e desconto não podem ser negativos."));
		} else if (draft.invoiceTotal().signum() <= 0) {
			missing.add(new MissingFiscalField("amounts", "O valor total da nota deve ser maior que zero."));
		}
		return missing;
	}

	/**
	 * Verifica os itens da nota.
	 *
	 * @param missing lista onde as pendências são acumuladas
	 * @param items   itens do rascunho
	 */
	private static void validateItems(List<MissingFiscalField> missing, List<InvoiceItem> items) {
		if (items == null || items.isEmpty()) {
			missing.add(new MissingFiscalField("items", "A nota precisa ter ao menos um produto."));
			return;
		}
		for (int index = 0; index < items.size(); index++) {
			InvoiceItem item = items.get(index);
			String prefix = "items[" + index + "]";
			String label = item.description() == null || item.description().isBlank() ? "Produto " + (index + 1)
					: item.description();
			requireText(missing, prefix + ".description", item.description(), 1, 120,
					"Informe a descrição do produto " + (index + 1) + ".");
			requireText(missing, prefix + ".code", item.code(), 1, 60, "Informe o código (SKU) de \"" + label + "\".");
			if (!digitsOnly(item.ncmCode()).matches("\\d{8}")) {
				missing.add(new MissingFiscalField(prefix + ".ncmCode", "Informe o NCM (8 dígitos) de \"" + label + "\"."));
			}
			if (item.quantity() == null || item.quantity().signum() <= 0) {
				missing.add(new MissingFiscalField(prefix + ".quantity",
						"A quantidade de \"" + label + "\" deve ser maior que zero."));
			}
			if (item.unitPrice() == null || item.unitPrice().signum() <= 0) {
				missing.add(new MissingFiscalField(prefix + ".unitPrice",
						"O valor unitário de \"" + label + "\" deve ser maior que zero."));
			}
		}
	}

	/**
	 * Verifica os campos obrigatórios de um endereço da NF-e.
	 *
	 * @param missing lista onde as pendências são acumuladas
	 * @param prefix  prefixo do caminho do campo
	 * @param address endereço a validar
	 */
	private static void validateAddress(List<MissingFiscalField> missing, String prefix, InvoiceAddress address) {
		if (address == null) {
			missing.add(new MissingFiscalField(prefix, "Informe o endereço completo."));
			return;
		}
		requireText(missing, prefix + ".street", address.street(), 2, 60, "Informe a rua (logradouro).");
		requireText(missing, prefix + ".streetNumber", address.streetNumber(), 1, 60,
				"Informe o número do endereço (use S/N se não houver).");
		requireText(missing, prefix + ".district", address.district(), 2, 60, "Informe o bairro.");
		requireText(missing, prefix + ".cityName", address.cityName(), 2, 60, "Informe a cidade.");
		if (!digitsOnly(address.cityIbgeCode()).matches("\\d{7}")) {
			missing.add(new MissingFiscalField(prefix + ".cityIbgeCode",
					"Código IBGE da cidade não encontrado. Confira o CEP."));
		}
		String state = address.stateCode() == null ? "" : address.stateCode().trim().toUpperCase(java.util.Locale.ROOT);
		if (!BrazilianDocuments.STATE_CODES.contains(state)) {
			missing.add(new MissingFiscalField(prefix + ".stateCode", "Informe a UF (sigla do estado)."));
		}
		if (!digitsOnly(address.zipCode()).matches("\\d{8}")) {
			missing.add(new MissingFiscalField(prefix + ".zipCode", "Informe um CEP válido (8 dígitos)."));
		}
	}

	/**
	 * Exige um texto com tamanho dentro dos limites do leiaute.
	 *
	 * @param missing   lista onde as pendências são acumuladas
	 * @param field     caminho do campo
	 * @param value     valor informado
	 * @param minLength tamanho mínimo
	 * @param maxLength tamanho máximo
	 * @param message   mensagem de pendência
	 */
	private static void requireText(List<MissingFiscalField> missing, String field, String value, int minLength,
			int maxLength, String message) {
		String trimmed = value == null ? "" : value.trim();
		if (trimmed.length() < minLength || trimmed.length() > maxLength) {
			missing.add(new MissingFiscalField(field, message));
		}
	}

	/**
	 * Remove tudo que não for dígito.
	 *
	 * @param value texto de entrada (pode ser nulo)
	 * @return somente os dígitos, ou texto vazio
	 */
	public static String digitsOnly(String value) {
		return BrazilianDocuments.digitsOnly(value);
	}

	/**
	 * Valida um CPF pelos dígitos verificadores.
	 *
	 * @param document CPF com ou sem máscara
	 * @return {@code true} quando válido
	 */
	public static boolean isValidCpf(String document) {
		return BrazilianDocuments.isValidCpf(document);
	}

	/**
	 * Valida um CNPJ pelos dígitos verificadores.
	 *
	 * @param document CNPJ com ou sem máscara
	 * @return {@code true} quando válido
	 */
	public static boolean isValidCnpj(String document) {
		return BrazilianDocuments.isValidCnpj(document);
	}
}
