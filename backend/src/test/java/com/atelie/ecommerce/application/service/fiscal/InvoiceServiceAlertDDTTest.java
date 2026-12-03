package com.atelie.ecommerce.application.service.fiscal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.notification.AlertDeduplicationService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.fiscal.model.FiscalProvider;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceAlertDDTTest {

	@Mock
	private com.atelie.ecommerce.application.service.fiscal.FiscalProviderFactory factory;
	@Mock
	private FiscalProvider provider;
	@Mock
	private StaffNotificationService staffNotificationService;
	@Mock
	private AlertDeduplicationService alertDeduplicationService;

	@InjectMocks
	private InvoiceService invoiceService;

	@BeforeEach
	void setUp() throws Exception {
		java.lang.reflect.Field f1 = InvoiceService.class.getDeclaredField("staffNotificationService");
		f1.setAccessible(true);
		f1.set(invoiceService, staffNotificationService);
		java.lang.reflect.Field f2 = InvoiceService.class.getDeclaredField("alertDeduplicationService");
		f2.setAccessible(true);
		f2.set(invoiceService, alertDeduplicationService);
	}

	@Test
	void emitInvoice_ProviderThrows_TriggersAlert() {
		when(factory.getActiveProvider()).thenReturn(java.util.Optional.of(provider));
		when(provider.getProviderName()).thenReturn("Bling");
		org.mockito.Mockito.doThrow(new RuntimeException("boom")).when(provider).emitInvoice(any());

		when(alertDeduplicationService.shouldSend(any(), any(), any(long.class))).thenReturn(true);

		invoiceService.emitInvoiceForOrder(UUID.randomUUID());

		verify(staffNotificationService).notifyStaff(
				org.mockito.ArgumentMatchers.eq(StaffNotificationType.INVOICE_EMISSION_FAILED),
				org.mockito.ArgumentMatchers.argThat((java.util.Map<String, Object> m) -> true));
	}

	@Test
	void emitInvoice_NoProvider_NoAlert() {
		when(factory.getActiveProvider()).thenReturn(java.util.Optional.empty());

		invoiceService.emitInvoiceForOrder(UUID.randomUUID());

		verify(staffNotificationService, never()).notifyStaff(
				org.mockito.ArgumentMatchers.any(StaffNotificationType.class),
				org.mockito.ArgumentMatchers.argThat((java.util.Map<String, Object> m) -> true));
	}
}