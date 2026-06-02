package com.atelie.ecommerce.application.service.user;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.User;
import com.atelie.ecommerce.domain.media.MediaGateway;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

/**
 * Regressão LGPD: garante que o UserProfileService NÃO registra CPF/celular em
 * claro nos logs — provando que o mascaramento (PiiMaskingUtil) está realmente
 * conectado ao fluxo, e não apenas disponível como utilitário.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: UserProfileService - Mascaramento de PII em logs (LGPD)")
class UserProfileServiceLoggingDDTTest {

	private static final String RAW_CPF = "12345678901";
	private static final String RAW_PHONE = "11963212172";

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private CommunicationService communicationService;

	@Mock
	private MediaGateway mediaGateway;

	private UserProfileService userProfileService;

	private Logger serviceLogger;
	private ListAppender<ILoggingEvent> appender;

	@BeforeEach
	void setUp() {
		userProfileService = new UserProfileService(userRepository, passwordEncoder, communicationService, mediaGateway);

		serviceLogger = (Logger) LoggerFactory.getLogger(UserProfileService.class);
		appender = new ListAppender<>();
		appender.start();
		serviceLogger.addAppender(appender);
		serviceLogger.setLevel(Level.DEBUG);
	}

	@AfterEach
	void tearDown() {
		serviceLogger.detachAppender(appender);
	}

	@Test
	@DisplayName("[SD] updateProfileIfMissing não vaza CPF/celular bruto e usa valores mascarados")
	void updateProfileIfMissing_masksDocumentAndPhoneInLogs() {
		UUID userId = UUID.randomUUID();
		User user = User.builder().id(userId).name("Fulana").email("fulana@dominio.com").document(null).cellphone(null)
				.build();
		when(userRepository.findById(userId)).thenReturn(Optional.of(user));

		userProfileService.updateProfileIfMissing(userId, RAW_CPF, "CPF", RAW_PHONE);

		List<ILoggingEvent> events = appender.list;
		String allLogs = events.stream().map(ILoggingEvent::getFormattedMessage).reduce("", (acc, msg) -> acc + "\n" + msg);

		assertFalse(allLogs.contains(RAW_CPF), "CPF bruto vazou nos logs: " + allLogs);
		assertFalse(allLogs.contains(RAW_PHONE), "Celular bruto vazou nos logs: " + allLogs);
		assertTrue(allLogs.contains("***.***.***-01"), "Documento mascarado esperado nos logs: " + allLogs);
		assertTrue(allLogs.contains("****2172"), "Celular mascarado esperado nos logs: " + allLogs);
	}
}
