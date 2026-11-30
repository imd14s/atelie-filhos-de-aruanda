package com.atelie.ecommerce.application.service.notification;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationConfig;
import com.atelie.ecommerce.domain.notification.model.StaffNotificationType;
import com.atelie.ecommerce.domain.notification.repository.StaffNotificationRepository;

@ExtendWith(MockitoExtension.class)
class StaffNotificationServiceNewTypesDDTTest {

	@Mock
	private StaffNotificationRepository repository;
	@Mock
	private UserRepository userRepository;
	@Mock
	private CommunicationService communicationService;
	@InjectMocks
	private StaffNotificationService service;

	private static final Map<StaffNotificationType, AutomationType> EXPECTED = Map.ofEntries(
			Map.entry(StaffNotificationType.PAYMENT_INCONSISTENCY, AutomationType.STAFF_PAYMENT_INCONSISTENCY),
			Map.entry(StaffNotificationType.ORDER_PAYMENT_UPDATE_FAILED, AutomationType.STAFF_ORDER_PAYMENT_UPDATE_FAILED),
			Map.entry(StaffNotificationType.WEBHOOK_INVALID_SIGNATURE, AutomationType.STAFF_WEBHOOK_INVALID_SIGNATURE),
			Map.entry(StaffNotificationType.STOCK_NEGATIVE, AutomationType.STAFF_STOCK_NEGATIVE),
			Map.entry(StaffNotificationType.INVOICE_EMISSION_FAILED, AutomationType.STAFF_INVOICE_EMISSION_FAILED),
			Map.entry(StaffNotificationType.EMAIL_DELIVERY_FAILED, AutomationType.STAFF_EMAIL_DELIVERY_FAILED),
			Map.entry(StaffNotificationType.DATABASE_OR_STORAGE_UNAVAILABLE, AutomationType.STAFF_DATABASE_OR_STORAGE_UNAVAILABLE),
			Map.entry(StaffNotificationType.SECURITY_BRUTE_FORCE, AutomationType.STAFF_SECURITY_BRUTE_FORCE),
			Map.entry(StaffNotificationType.SECURITY_TOKEN_REUSE, AutomationType.STAFF_SECURITY_TOKEN_REUSE),
			Map.entry(StaffNotificationType.ALL_SHIPPING_PROVIDERS_FAILED, AutomationType.STAFF_ALL_SHIPPING_PROVIDERS_FAILED),
			Map.entry(StaffNotificationType.SHIPPING_LABEL_FAILED, AutomationType.STAFF_SHIPPING_LABEL_FAILED),
			Map.entry(StaffNotificationType.SHIPPING_WEBHOOK_FAILED, AutomationType.STAFF_SHIPPING_WEBHOOK_FAILED),
			Map.entry(StaffNotificationType.LOW_STOCK_ALERT, AutomationType.STAFF_LOW_STOCK_ALERT),
			Map.entry(StaffNotificationType.SUBSCRIPTION_RENEWAL_FAILED, AutomationType.STAFF_SUBSCRIPTION_RENEWAL_FAILED),
			Map.entry(StaffNotificationType.SCHEDULER_FAILURE, AutomationType.STAFF_SCHEDULER_FAILURE),
			Map.entry(StaffNotificationType.RATE_LIMIT_ABUSE, AutomationType.STAFF_RATE_LIMIT_ABUSE),
			Map.entry(StaffNotificationType.METHOD_NOT_ALLOWED_SCAN, AutomationType.STAFF_METHOD_NOT_ALLOWED_SCAN),
			Map.entry(StaffNotificationType.CROSS_APP_ACCESS_ATTEMPT, AutomationType.STAFF_CROSS_APP_ACCESS_ATTEMPT),
			Map.entry(StaffNotificationType.COUPON_ABUSE, AutomationType.STAFF_COUPON_ABUSE),
			Map.entry(StaffNotificationType.MEDIA_NOT_FOUND, AutomationType.STAFF_MEDIA_NOT_FOUND));

	@Test
	void allNewTypes_MapToCorrectAutomationType() {
		UUID userId = UUID.randomUUID();
		User staffUser = User.builder().id(userId).email("staff@example.com").name("Staff").build();
		for (Map.Entry<StaffNotificationType, AutomationType> entry : EXPECTED.entrySet()) {
			StaffNotificationType type = entry.getKey();
			AutomationType expectedAutomation = entry.getValue();
			StaffNotificationConfig config = StaffNotificationConfig.builder().id(UUID.randomUUID()).userId(userId)
					.eventType(type).enabled(true).build();
			when(repository.findByEventTypeAndEnabled(type, true)).thenReturn(List.of(config));
			when(userRepository.findById(userId)).thenReturn(java.util.Optional.of(staffUser));

			service.notifyStaff(type, EmailContext.empty());

			verify(communicationService, times(1)).sendAutomation(eq(expectedAutomation), eq("staff@example.com"),
					any(EmailContext.class));
			// reset mocks for next iteration
			org.mockito.Mockito.reset(repository, userRepository, communicationService);
		}
		assertNotNull(EXPECTED);
	}
}