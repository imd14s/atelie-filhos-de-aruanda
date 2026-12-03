package com.atelie.ecommerce.application.service.marketing;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.notification.AlertDeduplicationService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.marketing.gateway.EmailQueueGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;

@ExtendWith(MockitoExtension.class)
class EmailEventListenerAlertDDTTest {

	@Mock
	private EmailQueueGateway emailQueueGateway;
	@Mock
	private EmailService emailService;
	@Mock
	private EmailCampaignService campaignService;
	@Mock
	private org.springframework.scheduling.TaskScheduler taskScheduler;
	@Mock
	private StaffNotificationService staffNotificationService;
	@Mock
	private AlertDeduplicationService alertDeduplicationService;

	@InjectMocks
	private EmailEventListener listener;

	@BeforeEach
	void setUp() throws Exception {
		java.lang.reflect.Field f1 = EmailEventListener.class.getDeclaredField("staffNotificationService");
		f1.setAccessible(true);
		f1.set(listener, staffNotificationService);
		java.lang.reflect.Field f2 = EmailEventListener.class.getDeclaredField("alertDeduplicationService");
		f2.setAccessible(true);
		f2.set(listener, alertDeduplicationService);
	}

	@Test
	void processDelivery_FailsThreeTimes_TriggersAlert() throws Exception {
		UUID emailId = UUID.randomUUID();
		EmailQueue email = EmailQueue.builder().id(emailId).recipient("a@b.com").subject("s")
				.status(EmailQueue.EmailStatus.PENDING).retryCount(2).build();
		when(emailQueueGateway.findById(emailId)).thenReturn(Optional.of(email));
		org.mockito.Mockito.doThrow(new RuntimeException("smtp down")).when(emailService).sendEmail(any());
		when(alertDeduplicationService.shouldSend(any(), any(), any(long.class))).thenReturn(true);

		listener.processDelivery(emailId);

		verify(staffNotificationService).notifyStaff(
				org.mockito.ArgumentMatchers.eq(StaffNotificationType.EMAIL_DELIVERY_FAILED),
				org.mockito.ArgumentMatchers.argThat((java.util.Map<String, Object> m) -> true));
	}

	@Test
	void processDelivery_FailsOnce_NoAlert() throws Exception {
		UUID emailId = UUID.randomUUID();
		EmailQueue email = EmailQueue.builder().id(emailId).recipient("a@b.com").subject("s")
				.status(EmailQueue.EmailStatus.PENDING).retryCount(0).build();
		when(emailQueueGateway.findById(emailId)).thenReturn(Optional.of(email));
		org.mockito.Mockito.doThrow(new RuntimeException("smtp down")).when(emailService).sendEmail(any());

		listener.processDelivery(emailId);

		verify(staffNotificationService, never()).notifyStaff(
				org.mockito.ArgumentMatchers.any(StaffNotificationType.class),
				org.mockito.ArgumentMatchers.argThat((java.util.Map<String, Object> m) -> true));
	}
}