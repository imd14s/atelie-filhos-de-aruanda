package com.atelie.ecommerce.application.service.fiscal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.domain.finance.gateway.ManualSaleGateway;
import com.atelie.ecommerce.domain.finance.model.ManualSale;
import com.atelie.ecommerce.domain.fiscal.FiscalFixtures;
import com.atelie.ecommerce.domain.fiscal.gateway.CityCodeLookup;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalInvoiceGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.VariantFiscalGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.VariantFiscalGateway.VariantFiscalData;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceStatus;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.InvoicePaymentMethod;
import com.atelie.ecommerce.domain.fiscal.model.MissingFiscalField;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

/**
 * Testes da preparação do rascunho da NF-e a partir de pedido e de venda
 * manual.
 */
@ExtendWith(MockitoExtension.class)
class InvoiceDraftServiceDDTTest {

	@Mock
	private OrderRepository orderRepository;
	@Mock
	private ManualSaleGateway manualSaleGateway;
	@Mock
	private FiscalSettingsGateway settingsGateway;
	@Mock
	private FiscalInvoiceGateway invoiceGateway;
	@Mock
	private VariantFiscalGateway variantFiscalGateway;
	@Mock
	private CityCodeLookup cityCodeLookup;

	private InvoiceDraftService service;
	private final UUID variantId = UUID.randomUUID();

	/**
	 * Cria o serviço com configuração pronta e IBGE de São Paulo.
	 */
	@BeforeEach
	void setUp() {
		service = new InvoiceDraftService(orderRepository, manualSaleGateway, settingsGateway, invoiceGateway,
				variantFiscalGateway, cityCodeLookup);
		lenient().when(settingsGateway.findCurrent())
				.thenReturn(Optional.of(FiscalFixtures.readySettings(FiscalEnvironment.HOMOLOGATION)));
		lenient().when(cityCodeLookup.findIbgeCodeByZipCode("01001000")).thenReturn(Optional.of("3550308"));
		lenient().when(invoiceGateway.findBySource(any(), any())).thenReturn(List.of());
	}

	@Test
	@DisplayName("P01: pedido completo gera rascunho sem pendências, com IBGE, NCM lembrado e pagamento")
	void prepareForOrder_Complete_ShouldHaveNoMissing() {
		UUID orderId = UUID.randomUUID();
		when(orderRepository.findById(orderId.toString())).thenReturn(Optional.of(order(orderId)));
		when(variantFiscalGateway.findByVariantIds(List.of(variantId)))
				.thenReturn(Map.of(variantId, new VariantFiscalData("33074100", "7891234567895")));

		InvoicePreparation preparation = service.prepareForOrder(orderId);

		InvoiceDraft draft = preparation.draft();
		assertTrue(preparation.missingFields().isEmpty(), preparation.missingFields().toString());
		assertEquals("3550308", draft.recipient().address().cityIbgeCode());
		assertEquals("33074100", draft.items().get(0).ncmCode());
		assertEquals("Incenso - Arruda", draft.items().get(0).description());
		assertEquals(InvoicePaymentMethod.PIX, draft.paymentMethod());
		assertEquals(false, draft.inPerson());
	}

	@Test
	@DisplayName("P02: venda manual pede os dados do cliente e usa o NCM padrão da loja")
	void prepareForManualSale_ShouldAskCustomerData() {
		UUID saleId = UUID.randomUUID();
		when(manualSaleGateway.findById(saleId)).thenReturn(Optional.of(new ManualSale(saleId, LocalDate.now(), 2,
				null, "Guia de proteção", "GUIA-01", null, null, new BigDecimal("25.00"), new BigDecimal("50.00"),
				UUID.randomUUID(), "Feira", BigDecimal.ONE, BigDecimal.ONE, false, false, null, "admin", null)));

		InvoicePreparation preparation = service.prepareForManualSale(saleId);

		List<String> fields = preparation.missingFields().stream().map(MissingFiscalField::field).toList();
		assertTrue(fields.contains("recipient.name"));
		assertTrue(fields.contains("recipient.document"));
		assertTrue(fields.contains("paymentMethod"));
		assertTrue(fields.stream().noneMatch(field -> field.contains("ncmCode")), "NCM padrão deveria ser aplicado");
		assertTrue(preparation.draft().inPerson());
		assertNull(preparation.draft().recipient().name());
	}

	@Test
	@DisplayName("P03: reenvio reaproveita os dados da última tentativa rejeitada")
	void prepareForManualSale_Retry_ShouldReuseLastDraft() {
		UUID saleId = UUID.randomUUID();
		InvoiceDraft previous = FiscalFixtures.readyDraft();
		when(manualSaleGateway.findById(saleId)).thenReturn(Optional.of(new ManualSale(saleId, LocalDate.now(), 1,
				null, "Vela", null, null, null, BigDecimal.TEN, BigDecimal.TEN, UUID.randomUUID(), "Feira",
				BigDecimal.ONE, BigDecimal.ONE, false, false, null, "admin", null)));
		when(invoiceGateway.findBySource(FiscalInvoiceSource.MANUAL_SALE, saleId.toString()))
				.thenReturn(List.of(new FiscalInvoice(UUID.randomUUID(), FiscalInvoiceSource.MANUAL_SALE, null, saleId,
						saleId.toString(), FiscalEnvironment.HOMOLOGATION, 1, 4L, null, null,
						FiscalInvoiceStatus.REJECTED, "778", "NCM inexistente", "Maria", FiscalFixtures.VALID_CPF,
						BigDecimal.TEN, null, previous, OffsetDateTime.now(), null, null, "admin", null, null)));

		InvoicePreparation preparation = service.prepareForManualSale(saleId);

		assertEquals(previous.recipient().name(), preparation.draft().recipient().name());
		assertEquals(1, preparation.existingInvoices().size());
		assertSame(FiscalInvoiceStatus.REJECTED, preparation.existingInvoices().get(0).status());
	}

	/**
	 * Monta um pedido pago completo entregue em São Paulo.
	 *
	 * @param orderId identificador
	 * @return pedido
	 */
	private Order order(UUID orderId) {
		Order order = new Order();
		order.setId(orderId.toString());
		order.setOrderNumber("1001");
		order.setCustomerName("Maria da Silva");
		order.setCustomerDocument("529.982.247-25");
		order.setShippingStreet("Praça da Sé");
		order.setShippingNumber("100");
		order.setShippingNeighborhood("Sé");
		order.setShippingCity("São Paulo");
		order.setShippingState("SP");
		order.setShippingZipCode("01001-000");
		order.setShippingCost(new BigDecimal("20.00"));
		order.setPaymentMethod("pix");
		OrderItem item = new OrderItem();
		item.setVariantId(variantId.toString());
		item.setSku("INC-ARR");
		item.setProductTitle("Incenso");
		item.setColor("Arruda");
		item.setQuantity(2);
		item.setPrice(new BigDecimal("15.00"));
		order.setItems(List.of(item));
		return order;
	}
}
