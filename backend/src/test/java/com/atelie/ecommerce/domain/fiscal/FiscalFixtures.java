package com.atelie.ecommerce.domain.fiscal;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceAddress;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceItem;
import com.atelie.ecommerce.domain.fiscal.model.InvoicePaymentMethod;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceRecipient;

/**
 * Dados fiscais válidos reutilizados pelos testes de NF-e.
 */
public final class FiscalFixtures {

	/** CNPJ válido (dígitos verificadores corretos). */
	public static final String VALID_CNPJ = "11222333000181";

	/** CPF válido (dígitos verificadores corretos). */
	public static final String VALID_CPF = "52998224725";

	/** Momento fixo usado nos testes. */
	public static final OffsetDateTime NOW = OffsetDateTime.of(2026, 12, 5, 15, 0, 0, 0, ZoneOffset.UTC);

	/**
	 * Classe utilitária: não instanciável.
	 */
	private FiscalFixtures() {
	}

	/**
	 * Endereço completo em São Paulo/SP.
	 *
	 * @return endereço válido
	 */
	public static InvoiceAddress saoPauloAddress() {
		return new InvoiceAddress("Rua das Flores", "100", "Sala 2", "Centro", "São Paulo", "3550308", "SP",
				"01001000");
	}

	/**
	 * Endereço completo no Rio de Janeiro/RJ.
	 *
	 * @return endereço válido em outra UF
	 */
	public static InvoiceAddress rioAddress() {
		return new InvoiceAddress("Avenida Atlântica", "500", null, "Copacabana", "Rio de Janeiro", "3304557", "RJ",
				"22010000");
	}

	/**
	 * Configuração completa do emitente MEI, com certificado.
	 *
	 * @param environment ambiente
	 * @return configuração pronta para emitir
	 */
	public static FiscalSettings readySettings(FiscalEnvironment environment) {
		return new FiscalSettings(UUID.randomUUID(), false, environment, 1, 10L, "Ateliê Filhos de Aruanda MEI",
				"Ateliê Filhos de Aruanda", VALID_CNPJ, "123456789012", saoPauloAddress(), "11999998888", "33074900",
				FiscalSettings.DEFAULT_OPERATION_NATURE, "Documento emitido por MEI", true, "ATELIE:" + VALID_CNPJ,
				NOW.plusYears(1), NOW);
	}

	/**
	 * Rascunho completo de venda online para cliente em SP.
	 *
	 * @return rascunho válido
	 */
	public static InvoiceDraft readyDraft() {
		return draftTo(saoPauloAddress(), false);
	}

	/**
	 * Rascunho completo com dois itens, frete e desconto.
	 *
	 * @param address  endereço do cliente
	 * @param inPerson venda presencial
	 * @return rascunho válido
	 */
	public static InvoiceDraft draftTo(InvoiceAddress address, boolean inPerson) {
		List<InvoiceItem> items = List.of(
				new InvoiceItem(UUID.randomUUID(), "VELA-7D-BR", "Vela 7 dias branca", "7891234567895", "34060000",
						new BigDecimal("2"), new BigDecimal("15.00")),
				new InvoiceItem(null, "GUIA-01", "Guia de proteção", null, "71171900", new BigDecimal("1"),
						new BigDecimal("40.00")));
		return new InvoiceDraft(FiscalInvoiceSource.ORDER, UUID.randomUUID(), "Pedido #1001",
				new InvoiceRecipient("Maria da Silva", VALID_CPF, "maria@example.com", "+55 (11) 98888-7777",
						address),
				items, new BigDecimal("20.00"), new BigDecimal("7.00"), InvoicePaymentMethod.PIX, inPerson, null);
	}
}
