package com.atelie.ecommerce.domain.fiscal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.domain.fiscal.model.FiscalDataValidator;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceAddress;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceItem;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceRecipient;
import com.atelie.ecommerce.domain.fiscal.model.MissingFiscalField;

/**
 * Testes orientados a dados das pendências que impedem a emissão da NF-e.
 */
class FiscalDataValidatorDDTTest {

	@Test
	@DisplayName("V01: configuração e rascunho completos não têm pendências")
	void completeData_ShouldHaveNoMissingFields() {
		assertTrue(FiscalDataValidator
				.validateSettings(FiscalFixtures.readySettings(FiscalEnvironment.HOMOLOGATION), FiscalFixtures.NOW)
				.isEmpty());
		assertTrue(FiscalDataValidator.validateDraft(FiscalFixtures.readyDraft()).isEmpty());
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("draftScenarios")
	@DisplayName("DDT: rascunho incompleto aponta exatamente o campo faltante")
	void incompleteDraft_ShouldPointMissingField(String scenario, UnaryOperator<InvoiceDraft> change,
			String expectedField) {
		List<MissingFiscalField> missing = FiscalDataValidator.validateDraft(change.apply(FiscalFixtures.readyDraft()));

		assertTrue(missing.stream().anyMatch(field -> field.field().equals(expectedField)),
				scenario + " - esperado " + expectedField + " em " + missing);
	}

	/**
	 * Cenários de rascunho com um único dado faltando ou inválido.
	 *
	 * @return cenários
	 */
	static Stream<Arguments> draftScenarios() {
		return Stream.of(
				Arguments.of("D01 CPF com dígito errado", recipient(r -> new InvoiceRecipient(r.name(), "52998224724",
						r.email(), r.phone(), r.address())), "recipient.document"),
				Arguments.of("D02 cliente sem nome", recipient(r -> new InvoiceRecipient(" ", r.document(), r.email(),
						r.phone(), r.address())), "recipient.name"),
				Arguments.of("D03 sem código IBGE", address(a -> a.withCityIbgeCode(null)),
						"recipient.address.cityIbgeCode"),
				Arguments.of("D04 CEP incompleto", address(a -> new InvoiceAddress(a.street(), a.streetNumber(),
						a.complement(), a.district(), a.cityName(), a.cityIbgeCode(), a.stateCode(), "0100")),
						"recipient.address.zipCode"),
				Arguments.of("D05 UF inexistente", address(a -> new InvoiceAddress(a.street(), a.streetNumber(),
						a.complement(), a.district(), a.cityName(), a.cityIbgeCode(), "XX", a.zipCode())),
						"recipient.address.stateCode"),
				Arguments.of("D06 item sem NCM", firstItem(i -> new InvoiceItem(i.variantId(), i.code(),
						i.description(), i.gtin(), null, i.quantity(), i.unitPrice())), "items[0].ncmCode"),
				Arguments.of("D07 item com quantidade zero", firstItem(i -> new InvoiceItem(i.variantId(), i.code(),
						i.description(), i.gtin(), i.ncmCode(), BigDecimal.ZERO, i.unitPrice())),
						"items[0].quantity"),
				Arguments.of("D08 nota sem itens", (UnaryOperator<InvoiceDraft>) draft -> new InvoiceDraft(
						draft.sourceType(), draft.sourceId(), draft.sourceLabel(), draft.recipient(), List.of(),
						draft.shippingAmount(), draft.discountAmount(), draft.paymentMethod(), draft.inPerson(), null),
						"items"),
				Arguments.of("D09 desconto maior que o total",
						(UnaryOperator<InvoiceDraft>) draft -> new InvoiceDraft(draft.sourceType(), draft.sourceId(),
								draft.sourceLabel(), draft.recipient(), draft.items(), BigDecimal.ZERO,
								new BigDecimal("999.00"), draft.paymentMethod(), draft.inPerson(), null),
						"amounts"),
				Arguments.of("D10 sem forma de pagamento",
						(UnaryOperator<InvoiceDraft>) draft -> new InvoiceDraft(draft.sourceType(), draft.sourceId(),
								draft.sourceLabel(), draft.recipient(), draft.items(), draft.shippingAmount(),
								draft.discountAmount(), null, draft.inPerson(), null),
						"paymentMethod"));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("settingsScenarios")
	@DisplayName("DDT: configuração incompleta impede emitir")
	void incompleteSettings_ShouldPointMissingField(String scenario, FiscalSettings settings, String expectedField) {
		List<MissingFiscalField> missing = FiscalDataValidator.validateSettings(settings, FiscalFixtures.NOW);

		assertTrue(missing.stream().anyMatch(field -> field.field().equals(expectedField)),
				scenario + " - esperado " + expectedField + " em " + missing);
	}

	/**
	 * Cenários de configuração do emitente incompleta.
	 *
	 * @return cenários
	 */
	static Stream<Arguments> settingsScenarios() {
		FiscalSettings ready = FiscalFixtures.readySettings(FiscalEnvironment.HOMOLOGATION);
		return Stream.of(
				Arguments.of("S01 padrão de fábrica sem certificado", FiscalSettings.defaults(), "certificate"),
				Arguments.of("S02 CNPJ inválido", withDocument(ready, "11222333000180"), "companyDocument"),
				Arguments.of("S03 certificado vencido", withExpiry(ready), "certificate"),
				Arguments.of("S04 padrão de fábrica sem razão social", FiscalSettings.defaults(), "legalName"),
				Arguments.of("S05 padrão de fábrica sem IBGE", FiscalSettings.defaults(), "address.cityIbgeCode"));
	}

	@Test
	@DisplayName("V02: CPF e CNPJ validados pelos dígitos verificadores")
	void documentValidation_ShouldUseCheckDigits() {
		assertTrue(FiscalDataValidator.isValidCpf("529.982.247-25"));
		assertEquals(false, FiscalDataValidator.isValidCpf("111.111.111-11"));
		assertTrue(FiscalDataValidator.isValidCnpj("11.222.333/0001-81"));
		assertEquals(false, FiscalDataValidator.isValidCnpj("00000000000000"));
	}

	/**
	 * Altera o destinatário do rascunho.
	 *
	 * @param change alteração
	 * @return operação sobre o rascunho
	 */
	private static UnaryOperator<InvoiceDraft> recipient(UnaryOperator<InvoiceRecipient> change) {
		return draft -> new InvoiceDraft(draft.sourceType(), draft.sourceId(), draft.sourceLabel(),
				change.apply(draft.recipient()), draft.items(), draft.shippingAmount(), draft.discountAmount(),
				draft.paymentMethod(), draft.inPerson(), draft.additionalInfo());
	}

	/**
	 * Altera o endereço do destinatário do rascunho.
	 *
	 * @param change alteração
	 * @return operação sobre o rascunho
	 */
	private static UnaryOperator<InvoiceDraft> address(UnaryOperator<InvoiceAddress> change) {
		return recipient(current -> new InvoiceRecipient(current.name(), current.document(), current.email(),
				current.phone(), change.apply(current.address())));
	}

	/**
	 * Altera o primeiro item do rascunho.
	 *
	 * @param change alteração
	 * @return operação sobre o rascunho
	 */
	private static UnaryOperator<InvoiceDraft> firstItem(UnaryOperator<InvoiceItem> change) {
		return draft -> {
			List<InvoiceItem> items = new java.util.ArrayList<>(draft.items());
			items.set(0, change.apply(items.get(0)));
			return new InvoiceDraft(draft.sourceType(), draft.sourceId(), draft.sourceLabel(), draft.recipient(),
					items, draft.shippingAmount(), draft.discountAmount(), draft.paymentMethod(), draft.inPerson(),
					draft.additionalInfo());
		};
	}

	/**
	 * Copia a configuração trocando o CNPJ.
	 *
	 * @param base     configuração base
	 * @param document novo CNPJ
	 * @return configuração alterada
	 */
	private static FiscalSettings withDocument(FiscalSettings base, String document) {
		return new FiscalSettings(base.id(), base.automaticEmission(), base.environment(), base.invoiceSeries(),
				base.nextInvoiceNumber(), base.legalName(), base.tradeName(), document, base.stateRegistration(),
				base.address(), base.phone(), base.defaultNcm(), base.operationNature(), base.additionalInfo(),
				base.certificateConfigured(), base.certificateHolder(), base.certificateExpiresAt(), base.updatedAt());
	}

	/**
	 * Copia a configuração com certificado vencido.
	 *
	 * @param base configuração base
	 * @return configuração com certificado vencido
	 */
	private static FiscalSettings withExpiry(FiscalSettings base) {
		return new FiscalSettings(base.id(), base.automaticEmission(), base.environment(), base.invoiceSeries(),
				base.nextInvoiceNumber(), base.legalName(), base.tradeName(), base.companyDocument(),
				base.stateRegistration(), base.address(), base.phone(), base.defaultNcm(), base.operationNature(),
				base.additionalInfo(), true, base.certificateHolder(), FiscalFixtures.NOW.minusDays(1),
				base.updatedAt());
	}
}
