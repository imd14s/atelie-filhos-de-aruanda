package com.atelie.ecommerce.application.service.fiscal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.atelie.ecommerce.application.service.notification.AlertDeduplicationService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.fiscal.FiscalFixtures;
import com.atelie.ecommerce.domain.fiscal.gateway.FiscalSettingsGateway;
import com.atelie.ecommerce.domain.fiscal.model.FiscalEnvironment;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceStatus;
import com.atelie.ecommerce.domain.fiscal.model.FiscalSettings;
import com.atelie.ecommerce.domain.fiscal.model.MissingFiscalField;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;

/**
 * Testes da emissão automática: liga/desliga, agendamento após o pagamento e
 * alertas quando a nota não pode ser emitida.
 */
@ExtendWith(MockitoExtension.class)
class AutomaticInvoiceDDTTest {

	@Mock
	private InvoiceDraftService draftService;
	@Mock
	private InvoiceEmissionService emissionService;
	@Mock
	private StaffNotificationService staffNotificationService;
	@Mock
	private AlertDeduplicationService alertDeduplicationService;
	@Mock
	private FiscalSettingsGateway settingsGateway;

	private AutomaticInvoiceJob job;
	private final UUID orderId = UUID.randomUUID();

	/**
	 * Cria o job com alertas liberados.
	 */
	@BeforeEach
	void setUp() {
		job = new AutomaticInvoiceJob(draftService, emissionService, staffNotificationService,
				alertDeduplicationService);
		lenient().when(alertDeduplicationService.shouldSend(anyString(), any(), anyLong())).thenReturn(true);
	}

	/**
	 * Limpa a sincronização de transação simulada.
	 */
	@AfterEach
	void tearDown() {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	@DisplayName("A01: emissão automática desligada não devolve provedor")
	void factory_AutomaticOff_ShouldReturnEmpty() {
		when(settingsGateway.findCurrent())
				.thenReturn(Optional.of(FiscalFixtures.readySettings(FiscalEnvironment.PRODUCTION)));
		FiscalProviderFactory factory = new FiscalProviderFactory(settingsGateway, mock(SefazFiscalProvider.class));

		assertTrue(factory.getActiveProvider().isEmpty());
	}

	@Test
	@DisplayName("A02: emissão automática ligada devolve o provedor Sefaz")
	void factory_AutomaticOn_ShouldReturnSefaz() {
		FiscalSettings ready = FiscalFixtures.readySettings(FiscalEnvironment.PRODUCTION);
		FiscalSettings automatic = new FiscalSettings(ready.id(), true, ready.environment(), ready.invoiceSeries(),
				ready.nextInvoiceNumber(), ready.legalName(), ready.tradeName(), ready.companyDocument(),
				ready.stateRegistration(), ready.address(), ready.phone(), ready.defaultNcm(), ready.operationNature(),
				ready.additionalInfo(), true, ready.certificateHolder(), ready.certificateExpiresAt(), null);
		when(settingsGateway.findCurrent()).thenReturn(Optional.of(automatic));
		SefazFiscalProvider provider = mock(SefazFiscalProvider.class);

		assertEquals(Optional.of(provider), new FiscalProviderFactory(settingsGateway, provider).getActiveProvider());
	}

	@Test
	@DisplayName("A03: dentro da transação do pagamento a emissão só roda após o commit")
	void provider_InsideTransaction_ShouldRunAfterCommit() {
		List<Runnable> executed = new ArrayList<>();
		SefazFiscalProvider provider = new SefazFiscalProvider(job, executed::add);
		TransactionSynchronizationManager.initSynchronization();

		assertEquals(SefazFiscalProvider.SCHEDULED, provider.emitInvoice(orderId));
		assertTrue(executed.isEmpty(), "não pode emitir antes do commit");

		TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
		assertEquals(1, executed.size());
	}

	@Test
	@DisplayName("A08: erro ao ler a configuração não interrompe a aprovação do pagamento")
	void factory_SettingsReadFails_ShouldReturnEmpty() {
		when(settingsGateway.findCurrent()).thenThrow(new IllegalStateException("banco fora"));
		FiscalProviderFactory factory = new FiscalProviderFactory(settingsGateway, mock(SefazFiscalProvider.class));

		assertTrue(factory.getActiveProvider().isEmpty());
	}

	@Test
	@DisplayName("A04: dados faltando geram alerta para a equipe e não emitem")
	void job_MissingData_ShouldAlert() {
		when(draftService.prepareForOrder(orderId)).thenReturn(new InvoicePreparation(FiscalFixtures.readyDraft(),
				List.of(new MissingFiscalField("items[0].ncmCode", "Informe o NCM.")), List.of(), List.of()));

		job.emitForOrder(orderId);

		verify(emissionService, never()).emit(any(), any());
		verify(staffNotificationService).notifyStaff(eq(StaffNotificationType.INVOICE_EMISSION_FAILED),
				org.mockito.ArgumentMatchers.<Map<String, Object>>argThat(
						context -> context.get("reason").toString().contains("Informe o NCM.")));
	}

	@Test
	@DisplayName("A05: nota autorizada não gera alerta")
	void job_Authorized_ShouldNotAlert() {
		when(draftService.prepareForOrder(orderId)).thenReturn(
				new InvoicePreparation(FiscalFixtures.readyDraft(), List.of(), List.of(), List.of()));
		when(emissionService.emit(any(), eq(null))).thenReturn(invoice(FiscalInvoiceStatus.AUTHORIZED));

		job.emitForOrder(orderId);

		verify(staffNotificationService, never()).notifyStaff(any(StaffNotificationType.class), any(Map.class));
	}

	@Test
	@DisplayName("A06: erro inesperado nunca escapa do job e vira alerta")
	void job_UnexpectedError_ShouldAlertWithoutThrowing() {
		when(draftService.prepareForOrder(orderId)).thenThrow(new IllegalStateException("banco fora"));

		job.emitForOrder(orderId);

		verify(staffNotificationService).notifyStaff(eq(StaffNotificationType.INVOICE_EMISSION_FAILED),
				any(Map.class));
	}

	@Test
	@DisplayName("A07: pedido que já tem nota não é emitido de novo")
	void job_AlreadyIssued_ShouldSkip() {
		when(draftService.prepareForOrder(orderId)).thenReturn(new InvoicePreparation(FiscalFixtures.readyDraft(),
				List.of(), List.of(), List.of(invoice(FiscalInvoiceStatus.AUTHORIZED))));

		job.emitForOrder(orderId);

		verify(emissionService, never()).emit(any(), any());
	}

	/**
	 * Cria uma nota do pedido com a situação informada.
	 *
	 * @param status situação
	 * @return nota
	 */
	private FiscalInvoice invoice(FiscalInvoiceStatus status) {
		return new FiscalInvoice(UUID.randomUUID(), FiscalInvoiceSource.ORDER, orderId, null, orderId.toString(),
				FiscalEnvironment.PRODUCTION, 1, 1L, null, null, status, "100", "ok", "Maria",
				FiscalFixtures.VALID_CPF, BigDecimal.TEN, null, null, OffsetDateTime.now(), null, null, null, null,
				null);
	}
}
