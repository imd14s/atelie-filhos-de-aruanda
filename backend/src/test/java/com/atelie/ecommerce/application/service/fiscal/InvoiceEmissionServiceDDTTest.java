package com.atelie.ecommerce.application.service.fiscal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.exception.ConflictException;
import com.atelie.ecommerce.domain.fiscal.FiscalFixtures;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalInvoiceGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.SefazGateway;
import com.atelie.ecommerce.domain.fiscal.gateway.VariantFiscalGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalCertificate;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceStatus;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceDraft;
import com.atelie.ecommerce.domain.fiscal.model.InvoiceRecipient;
import com.atelie.ecommerce.domain.fiscal.model.SefazOutcome;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;

/**
 * Testes do fluxo de emissão e cancelamento de NF-e (Sefaz simulada).
 */
@ExtendWith(MockitoExtension.class)
class InvoiceEmissionServiceDDTTest {

	private static final String ACCESS_KEY = "35261211222333000181550010000000101123456786";

	@Mock
	private FiscalSettingsGateway settingsGateway;
	@Mock
	private FiscalInvoiceGateway invoiceGateway;
	@Mock
	private SefazGateway sefazGateway;
	@Mock
	private VariantFiscalGateway variantFiscalGateway;
	@Mock
	private InvoiceDraftService draftService;
	@Mock
	private OrderRepository orderRepository;
	@Mock
	private AuditService auditService;

	private InvoiceEmissionService service;
	private InvoiceDraft draft;
	private Order order;

	/**
	 * Prepara configuração pronta, pedido pago e gravação que devolve a própria
	 * nota com identificador.
	 */
	@BeforeEach
	void setUp() {
		service = new InvoiceEmissionService(settingsGateway, invoiceGateway, sefazGateway, variantFiscalGateway,
				draftService, orderRepository, auditService);
		draft = FiscalFixtures.readyDraft();
		order = new Order();
		order.setId(draft.sourceId().toString());
		order.setStatus(OrderStatus.PAID);
		lenient().when(settingsGateway.findCurrent())
				.thenReturn(Optional.of(FiscalFixtures.readySettings(FiscalEnvironment.HOMOLOGATION)));
		lenient().when(settingsGateway.findCertificate())
				.thenReturn(Optional.of(new FiscalCertificate(new byte[] {1, 2}, "senha")));
		lenient().when(draftService.complete(any())).thenAnswer(invocation -> invocation.getArgument(0));
		lenient().when(orderRepository.findById(draft.sourceId().toString())).thenReturn(Optional.of(order));
		lenient().when(invoiceGateway.save(any())).thenAnswer(invocation -> withId(invocation.getArgument(0)));
		lenient().when(settingsGateway.reserveNextInvoiceNumber()).thenReturn(10L);
	}

	@Test
	@DisplayName("E01: nota autorizada grava chave, XML, link no pedido e lembra o NCM")
	void emit_Authorized_ShouldStoreResultAndLinkOrder() {
		when(sefazGateway.authorize(any(), any(), any(), eq(10L), any()))
				.thenReturn(new SefazOutcome(true, true, "100", "Autorizado o uso da NF-e", ACCESS_KEY, "135260000001",
						"<nfeProc/>"));

		FiscalInvoice invoice = service.emit(draft, null);

		assertEquals(FiscalInvoiceStatus.AUTHORIZED, invoice.status());
		assertEquals(ACCESS_KEY, invoice.accessKey());
		assertEquals(10L, invoice.invoiceNumber());
		assertEquals(String.format(InvoiceEmissionService.DANFE_PATH, invoice.id()), order.getInvoiceUrl());
		verify(variantFiscalGateway).updateNcm(draft.items().get(0).variantId(), "34060000");
		verify(orderRepository).save(order);
	}

	@Test
	@DisplayName("E02: rejeição da Sefaz não vincula a nota ao pedido")
	void emit_Rejected_ShouldKeepOrderUntouched() {
		when(sefazGateway.authorize(any(), any(), any(), anyLong(), any()))
				.thenReturn(new SefazOutcome(false, true, "778", "NCM inexistente", ACCESS_KEY, null, null));

		FiscalInvoice invoice = service.emit(draft, null);

		assertEquals(FiscalInvoiceStatus.REJECTED, invoice.status());
		assertEquals("778", invoice.statusCode());
		assertNull(order.getInvoiceUrl());
		verify(orderRepository, never()).save(any());
	}

	@Test
	@DisplayName("E03: falha de comunicação fica como FAILED guardando a chave para conferência")
	void emit_CommunicationFailure_ShouldBeFailed() {
		when(sefazGateway.authorize(any(), any(), any(), anyLong(), any()))
				.thenReturn(new SefazOutcome(false, false, null, "timeout", ACCESS_KEY, null, null));

		FiscalInvoice invoice = service.emit(draft, null);

		assertEquals(FiscalInvoiceStatus.FAILED, invoice.status());
		assertEquals(ACCESS_KEY, invoice.accessKey());
	}

	@Test
	@DisplayName("E04: reenvio de nota rejeitada reaproveita o mesmo número")
	void emit_RetryRejected_ShouldReuseNumber() {
		FiscalInvoice rejected = invoice(FiscalInvoiceStatus.REJECTED, 7L);
		when(invoiceGateway.findBySource(FiscalInvoiceSource.ORDER, draft.sourceId().toString()))
				.thenReturn(List.of(rejected));
		when(sefazGateway.authorize(any(), any(), any(), eq(7L), any())).thenReturn(
				new SefazOutcome(true, true, "100", "Autorizado", ACCESS_KEY, "135", "<nfeProc/>"));

		FiscalInvoice invoice = service.emit(draft, null);

		assertEquals(rejected.id(), invoice.id());
		assertEquals(7L, invoice.invoiceNumber());
		verify(settingsGateway, never()).reserveNextInvoiceNumber();
	}

	@Test
	@DisplayName("E09: nota presa em processamento há mais de 15 minutos pode ser reenviada com o mesmo número")
	void emit_StaleProcessing_ShouldRetrySameNumber() {
		FiscalInvoice stale = withUpdatedAt(invoice(FiscalInvoiceStatus.PROCESSING, 9L),
				OffsetDateTime.now().minusMinutes(FiscalInvoice.STALE_PROCESSING_MINUTES + 1));
		when(invoiceGateway.findBySource(FiscalInvoiceSource.ORDER, draft.sourceId().toString()))
				.thenReturn(List.of(stale));
		when(sefazGateway.authorize(any(), any(), any(), eq(9L), any())).thenReturn(
				new SefazOutcome(true, true, "100", "Autorizado", ACCESS_KEY, "135", "<nfeProc/>"));

		FiscalInvoice invoice = service.emit(draft, null);

		assertEquals(stale.id(), invoice.id());
		assertEquals(FiscalInvoiceStatus.AUTHORIZED, invoice.status());
		verify(settingsGateway, never()).reserveNextInvoiceNumber();
	}

	@Test
	@DisplayName("E10: nota em processamento recente continua bloqueando nova emissão")
	void emit_RecentProcessing_ShouldConflict() {
		when(invoiceGateway.findBySource(FiscalInvoiceSource.ORDER, draft.sourceId().toString()))
				.thenReturn(List.of(withUpdatedAt(invoice(FiscalInvoiceStatus.PROCESSING, 9L), OffsetDateTime.now())));

		assertThrows(ConflictException.class, () -> service.emit(draft, null));
	}

	@Test
	@DisplayName("E05: venda com nota autorizada não emite outra")
	void emit_AlreadyAuthorized_ShouldConflict() {
		when(invoiceGateway.findBySource(FiscalInvoiceSource.ORDER, draft.sourceId().toString()))
				.thenReturn(List.of(invoice(FiscalInvoiceStatus.AUTHORIZED, 3L)));

		assertThrows(ConflictException.class, () -> service.emit(draft, null));
		verify(sefazGateway, never()).authorize(any(), any(), any(), anyLong(), any());
		verify(settingsGateway, never()).reserveNextInvoiceNumber();
	}

	@Test
	@DisplayName("E06: dados faltando bloqueiam antes de reservar número ou falar com a Sefaz")
	void emit_MissingData_ShouldNotCallSefaz() {
		InvoiceDraft incomplete = new InvoiceDraft(draft.sourceType(), draft.sourceId(), draft.sourceLabel(),
				new InvoiceRecipient(null, null, null, null, draft.recipient().address()), draft.items(),
				draft.shippingAmount(), draft.discountAmount(), draft.paymentMethod(), false, null);

		BusinessException exception = assertThrows(BusinessException.class, () -> service.emit(incomplete, null));

		assertEquals(true, exception.getMessage().contains("CPF ou CNPJ"));
		verify(settingsGateway, never()).reserveNextInvoiceNumber();
		verify(sefazGateway, never()).authorize(any(), any(), any(), anyLong(), any());
	}

	@Test
	@DisplayName("E07: configuração sem certificado bloqueia a emissão")
	void emit_SettingsIncomplete_ShouldFail() {
		when(settingsGateway.findCurrent()).thenReturn(Optional.of(FiscalSettings.defaults()));

		assertThrows(BusinessException.class, () -> service.emit(draft, null));
		verify(sefazGateway, never()).authorize(any(), any(), any(), anyLong(), any());
	}

	@Test
	@DisplayName("E08: pedido ainda não pago não pode ser faturado")
	void emit_PendingOrder_ShouldFail() {
		order.setStatus(OrderStatus.PENDING);

		assertThrows(BusinessException.class, () -> service.emit(draft, null));
		verify(sefazGateway, never()).authorize(any(), any(), any(), anyLong(), any());
	}

	@Test
	@DisplayName("C01: cancelamento exige justificativa de 15 a 255 caracteres")
	void cancel_ShortReason_ShouldFail() {
		FiscalInvoice authorized = invoice(FiscalInvoiceStatus.AUTHORIZED, 3L);
		when(invoiceGateway.findById(authorized.id())).thenReturn(Optional.of(authorized));

		assertThrows(BusinessException.class, () -> service.cancel(authorized.id(), "erro", null));
		verify(sefazGateway, never()).cancel(any(), any(), anyString(), anyString(), anyString());
	}

	@Test
	@DisplayName("C02: cancelamento registrado marca a nota e remove o link do pedido")
	void cancel_Registered_ShouldCancelAndUnlinkOrder() {
		FiscalInvoice authorized = invoice(FiscalInvoiceStatus.AUTHORIZED, 3L);
		order.setInvoiceUrl("link");
		when(invoiceGateway.findById(authorized.id())).thenReturn(Optional.of(authorized));
		when(sefazGateway.cancel(any(), any(), eq(ACCESS_KEY), eq("135"), anyString()))
				.thenReturn(new SefazOutcome(true, true, "135", "Evento registrado", ACCESS_KEY, "999", null));

		FiscalInvoice canceled = service.cancel(authorized.id(), "Cliente desistiu da compra", null);

		assertEquals(FiscalInvoiceStatus.CANCELED, canceled.status());
		assertEquals("Cliente desistiu da compra", canceled.cancelReason());
		assertNull(order.getInvoiceUrl());
	}

	@Test
	@DisplayName("C03: cancelamento recusado pela Sefaz mantém a nota autorizada")
	void cancel_Refused_ShouldKeepAuthorized() {
		FiscalInvoice authorized = invoice(FiscalInvoiceStatus.AUTHORIZED, 3L);
		when(invoiceGateway.findById(authorized.id())).thenReturn(Optional.of(authorized));
		when(sefazGateway.cancel(any(), any(), anyString(), anyString(), anyString()))
				.thenReturn(new SefazOutcome(false, true, "501", "Prazo de cancelamento superior", null, null, null));

		assertThrows(BusinessException.class,
				() -> service.cancel(authorized.id(), "Cliente desistiu da compra", null));
		verify(invoiceGateway, never()).save(any());
	}

	/**
	 * Cria uma nota existente do pedido do rascunho.
	 *
	 * @param status situação
	 * @param number número
	 * @return nota
	 */
	private FiscalInvoice invoice(FiscalInvoiceStatus status, long number) {
		return new FiscalInvoice(UUID.randomUUID(), FiscalInvoiceSource.ORDER, draft.sourceId(), null,
				draft.sourceId().toString(), FiscalEnvironment.HOMOLOGATION, 1, number, ACCESS_KEY, "135", status, null,
				null, "Maria", FiscalFixtures.VALID_CPF, BigDecimal.TEN, "<nfeProc/>", draft, OffsetDateTime.now(),
				null, null, "admin", OffsetDateTime.now(), OffsetDateTime.now());
	}

	/**
	 * Copia a nota com outra data de atualização.
	 *
	 * @param invoice   nota
	 * @param updatedAt nova data de atualização
	 * @return nota ajustada
	 */
	private static FiscalInvoice withUpdatedAt(FiscalInvoice invoice, OffsetDateTime updatedAt) {
		return new FiscalInvoice(invoice.id(), invoice.sourceType(), invoice.orderId(), invoice.manualSaleId(),
				invoice.sourceReference(), invoice.environment(), invoice.invoiceSeries(), invoice.invoiceNumber(),
				invoice.accessKey(), invoice.protocolNumber(), invoice.status(), invoice.statusCode(),
				invoice.statusMessage(), invoice.recipientName(), invoice.recipientDocument(), invoice.totalAmount(),
				invoice.authorizedXml(), invoice.draft(), invoice.issuedAt(), invoice.canceledAt(),
				invoice.cancelReason(), invoice.createdBy(), invoice.createdAt(), updatedAt);
	}

	/**
	 * Simula a gravação atribuindo identificador quando ausente.
	 *
	 * @param invoice nota recebida
	 * @return nota com identificador
	 */
	private static FiscalInvoice withId(FiscalInvoice invoice) {
		if (invoice.id() != null) {
			return invoice;
		}
		return new FiscalInvoice(UUID.randomUUID(), invoice.sourceType(), invoice.orderId(), invoice.manualSaleId(),
				invoice.sourceReference(), invoice.environment(), invoice.invoiceSeries(), invoice.invoiceNumber(),
				invoice.accessKey(), invoice.protocolNumber(), invoice.status(), invoice.statusCode(),
				invoice.statusMessage(), invoice.recipientName(), invoice.recipientDocument(), invoice.totalAmount(),
				invoice.authorizedXml(), invoice.draft(), invoice.issuedAt(), invoice.canceledAt(),
				invoice.cancelReason(), invoice.createdBy(), invoice.createdAt(), invoice.updatedAt());
	}

}
