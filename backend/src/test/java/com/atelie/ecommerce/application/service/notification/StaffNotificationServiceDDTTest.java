package com.atelie.ecommerce.application.service.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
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
class StaffNotificationServiceDDTTest {

	@Mock
	private StaffNotificationRepository repository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private CommunicationService communicationService;

	@InjectMocks
	private StaffNotificationService service;

	@Test
	void notifyStaff_ValidConfig_SendsNotification() {
		StaffNotificationType type = StaffNotificationType.ORDER_PLACED;
		UUID userId = UUID.randomUUID();
		EmailContext context = EmailContext.forStaffAlert("order-123", "Customer", java.math.BigDecimal.valueOf(100.0),
				"New order");

		StaffNotificationConfig config = StaffNotificationConfig.builder().id(UUID.randomUUID()).userId(userId)
				.eventType(type).enabled(true).build();

		User staffUser = User.builder().id(userId).email("staff@example.com").name("Staff Member").build();

		when(repository.findByEventTypeAndEnabled(type, true)).thenReturn(List.of(config));
		when(userRepository.findById(userId)).thenReturn(Optional.of(staffUser));
		doNothing().when(communicationService).sendAutomation(any(AutomationType.class), anyString(),
				any(EmailContext.class));

		service.notifyStaff(type, context);

		verify(communicationService, times(1)).sendAutomation(eq(AutomationType.STAFF_ORDER_PLACED),
				eq("staff@example.com"), any(EmailContext.class));
	}

	@Test
	void notifyStaff_NoConfigs_DoesNotSendNotification() {
		StaffNotificationType type = StaffNotificationType.ORDER_PLACED;
		EmailContext context = EmailContext.forStaffAlert("order-123", "Customer", java.math.BigDecimal.valueOf(100.0),
				"New order");

		when(repository.findByEventTypeAndEnabled(type, true)).thenReturn(List.of());

		service.notifyStaff(type, context);

		verify(communicationService, never()).sendAutomation(any(AutomationType.class), anyString(),
				any(EmailContext.class));
	}

	@Test
	void notifyStaff_DisabledConfig_DoesNotSend() {
		StaffNotificationType type = StaffNotificationType.ORDER_CANCELLED;
		UUID userId = UUID.randomUUID();
		EmailContext context = EmailContext.forStaffAlert("order-123", "Customer", java.math.BigDecimal.valueOf(100.0),
				"Cancelled");

		StaffNotificationConfig config = StaffNotificationConfig.builder().id(UUID.randomUUID()).userId(userId)
				.eventType(type).enabled(false).build();

		when(repository.findByEventTypeAndEnabled(type, true)).thenReturn(List.of());

		service.notifyStaff(type, context);

		verify(communicationService, never()).sendAutomation(any(AutomationType.class), anyString(),
				any(EmailContext.class));
	}

	@Test
	void notifyStaff_OrderCancelled_MapsToCorrectAutomationType() {
		StaffNotificationType type = StaffNotificationType.ORDER_CANCELLED;
		UUID userId = UUID.randomUUID();
		EmailContext context = EmailContext.forStaffAlert("order-123", "Customer", java.math.BigDecimal.valueOf(100.0),
		"Cancelled");

		StaffNotificationConfig config = StaffNotificationConfig.builder().id(UUID.randomUUID()).userId(userId)
		.eventType(type).enabled(true).build();

		User staffUser = User.builder().id(userId).email("staff@example.com").name("Staff Member").build();

		when(repository.findByEventTypeAndEnabled(type, true)).thenReturn(List.of(config));
		when(userRepository.findById(userId)).thenReturn(Optional.of(staffUser));
		doNothing().when(communicationService).sendAutomation(any(AutomationType.class), anyString(),
		any(EmailContext.class));

		service.notifyStaff(type, context);

		verify(communicationService, times(1)).sendAutomation(eq(AutomationType.STAFF_ORDER_CANCELLED), anyString(),
		any(EmailContext.class));
	}

	@Test
	void notifyStaff_NewContactMessage_MapsToAdminNewContact() {
		StaffNotificationType type = StaffNotificationType.NEW_CONTACT_MESSAGE;
		UUID userId = UUID.randomUUID();
		EmailContext context = EmailContext.forContactMessage("Maria", "maria@example.com", "Dúvida",
		"Preciso de ajuda");

		StaffNotificationConfig config = StaffNotificationConfig.builder().id(UUID.randomUUID()).userId(userId)
		.eventType(type).enabled(true).build();

		User staffUser = User.builder().id(userId).email("staff@example.com").name("Staff Member").build();

		when(repository.findByEventTypeAndEnabled(type, true)).thenReturn(List.of(config));
		when(userRepository.findById(userId)).thenReturn(Optional.of(staffUser));
		doNothing().when(communicationService).sendAutomation(any(AutomationType.class), anyString(),
		any(EmailContext.class));

		service.notifyStaff(type, context);

		verify(communicationService, times(1)).sendAutomation(eq(AutomationType.ADMIN_NEW_CONTACT),
		eq("staff@example.com"), any(EmailContext.class));
	}

	@Test
	void updateConfigs_NewConfig_CreatesConfig() {
		UUID userId = UUID.randomUUID();
		StaffNotificationType type = StaffNotificationType.ORDER_PLACED;

		StaffNotificationConfig newConfig = StaffNotificationConfig.builder().eventType(type).enabled(true).build();

		when(repository.findByUserIdAndEventType(userId, type)).thenReturn(Optional.empty());
		when(repository.save(any(StaffNotificationConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));

		service.updateConfigs(userId, List.of(newConfig));

		verify(repository, times(1)).save(any(StaffNotificationConfig.class));
	}

	@Test
	void updateConfigs_ExistingConfig_UpdatesEnabled() {
		UUID userId = UUID.randomUUID();
		StaffNotificationType type = StaffNotificationType.ORDER_PLACED;

		StaffNotificationConfig existingConfig = StaffNotificationConfig.builder().id(UUID.randomUUID()).userId(userId)
				.eventType(type).enabled(false).build();

		StaffNotificationConfig newConfig = StaffNotificationConfig.builder().eventType(type).enabled(true).build();

		when(repository.findByUserIdAndEventType(userId, type)).thenReturn(Optional.of(existingConfig));
		when(repository.save(any(StaffNotificationConfig.class))).thenAnswer(invocation -> invocation.getArgument(0));

		service.updateConfigs(userId, List.of(newConfig));

		verify(repository, times(1)).save(any(StaffNotificationConfig.class));
	}

	@Test
	void getConfigsByUserId_ReturnsConfigs() {
		UUID userId = UUID.randomUUID();
		StaffNotificationConfig config = StaffNotificationConfig.builder().id(UUID.randomUUID()).userId(userId)
				.eventType(StaffNotificationType.ORDER_PLACED).enabled(true).build();

		when(repository.findByUserId(userId)).thenReturn(List.of(config));

		List<StaffNotificationConfig> result = service.getConfigsByUserId(userId);

		assertEquals(1, result.size());
	}
}
