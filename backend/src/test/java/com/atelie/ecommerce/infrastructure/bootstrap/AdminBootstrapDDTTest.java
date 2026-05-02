package com.atelie.ecommerce.infrastructure.bootstrap;

import static org.mockito.Mockito.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.atelie.ecommerce.application.service.auth.UserApplicationService;

/**
 * DDT: AdminBootstrapDDTTest Matriz de dados para validação de bootstrap de admin.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: AdminBootstrap - Matriz de Inicialização")
class AdminBootstrapDDTTest {

	@Mock
	private UserApplicationService userApplicationService;

	@InjectMocks
	private AdminBootstrap adminBootstrap;

	@ParameterizedTest(name = "{index} => email={0}, pass={1}, expectedSync={2}")
	@MethodSource("provideBootstrapScenarios")
	@DisplayName("DDT: Bootstrap Execution Scenarios")
	void bootstrap_Execution(String email, String password, boolean expectedSync) {
		ReflectionTestUtils.setField(adminBootstrap, "adminEmail", email);
		ReflectionTestUtils.setField(adminBootstrap, "adminPassword", password);

		adminBootstrap.run();

		if (expectedSync) {
			verify(userApplicationService, times(1)).syncAdminUser(email, password);
		} else {
			verify(userApplicationService, never()).syncAdminUser(anyString(), anyString());
		}
	}

	private static Stream<Arguments> provideBootstrapScenarios() {
		return Stream.of(
				Arguments.of("admin@test.com", "password123", true), // [CF] Happy Path
				Arguments.of("", "password123", false), // [BC] Empty email
				Arguments.of(null, "password123", false), // [BC] Null email
				Arguments.of("admin@test.com", "", false), // [BC] Empty password
				Arguments.of("admin@test.com", null, false) // [BC] Null password
		);
	}
}
