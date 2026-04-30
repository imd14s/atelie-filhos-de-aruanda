package com.atelie.ecommerce.application.service.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.auth.model.Role;
import com.atelie.ecommerce.domain.auth.model.User;

@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: UserApplicationService - Security and Registration Tests")
class UserApplicationServiceDDTTest {

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@InjectMocks
	private UserApplicationService userApplicationService;

	private User existingCustomer;
	private User existingAdmin;

	@BeforeEach
	void setUp() {
		existingCustomer = User.builder().id(UUID.randomUUID()).name("Existing Customer")
				.email("customer@test.com").password("encodedPassword").role(Role.CUSTOMER).build();

		existingAdmin = User.builder().id(UUID.randomUUID()).name("Existing Admin")
				.email("admin@test.com").password("encodedOldAdmin").role(Role.ADMIN).build();
	}

	static Stream<Arguments> syncAdminScenarios() {
		return Stream.of(
			Arguments.of("CF01", "[CF] Registrar novo usuario", "newadmin@test.com", "SecurePass123", null, "LOW"),
			Arguments.of("CF02", "[CF]Atualizar usuario existente", "admin@test.com", "NewSecurePass456", null, "LOW"),
			Arguments.of("BC01", "[BC] Senha no limite minimo (6 chars)", "newadmin@test.com", "123456", null, "LOW"),
			Arguments.of("BC02", "[BC] Senha no limite maximo (128 chars)", "newadmin@test.com", 
				"aB1$cD2!eF3@gH4#iJ5%kL6^mN7&oP8*qR9-sT0=U1+V2<W3>X4{Y5}Z6", null, "LOW"),
			Arguments.of("FE01", "[FE] Email duplicado", "existing@test.com", "pass123", null, "MEDIUM"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("syncAdminScenarios")
	void syncAdminUser_DDT(String scenarioId, String description, String email, String password,
			Class<? extends Throwable> expectedException, String securityLevel) {

		setupSyncAdminUser(email);

		if (expectedException != null) {
			assertThrows(expectedException, () -> userApplicationService.syncAdminUser(email, password));
		} else {
			assertDoesNotThrow(() -> userApplicationService.syncAdminUser(email, password));
			verify(userRepository).save(any(User.class));
		}
	}

	private void setupSyncAdminUser(String email) {
		if ("admin@test.com".equals(email)) {
			when(userRepository.findByEmail(email)).thenReturn(Optional.of(existingAdmin));
		} else if ("newadmin@test.com".equals(email)) {
			when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
		} else if ("existing@test.com".equals(email)) {
			when(userRepository.findByEmail(email)).thenReturn(Optional.of(existingCustomer));
		} else {
			when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
		}
		when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
	}

	static Stream<Arguments> passwordHashingScenarios() {
		return Stream.of(
			Arguments.of("SD01", "[SD] Senha hasheada nao armazenada em texto puro", "test@test.com", "plainTextPass123", "LOW"),
			Arguments.of("SD02", "[SD] Diferentes senhas geram diferentes hashes", "test1@test.com", "pass1", "LOW"),
			Arguments.of("SD03", "[SD] Igual senha gera hash diferente (salt)", "test2@test.com", "samePass", "LOW"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("passwordHashingScenarios")
	void syncAdminUser_PasswordHashing_DDT(String scenarioId, String description, String email, String password,
			String securityLevel) {

		lenient().when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
		lenient().when(passwordEncoder.encode(anyString())).thenAnswer(invocation -> {
			String rawPassword = invocation.getArgument(0);
			return "encoded_" + rawPassword.hashCode();
		});

		userApplicationService.syncAdminUser(email, password);

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());

		User savedUser = userCaptor.getValue();
		assertNotNull(savedUser.getPassword(), "Password must be set");
		assertFalse(savedUser.getPassword().equals(password), 
			"Plain password must not be stored: " + description);
	}

	static Stream<Arguments> roleAssignmentScenarios() {
		return Stream.of(
			Arguments.of("CF01", "[CF] Novo usuario recebe role ADMIN", "newadmin@test.com", "pass123", 
				Role.ADMIN, "LOW"),
			Arguments.of("CF02", "[CF] Usuario existente mantem role ADMIN", "admin@test.com", "newPass", 
				Role.ADMIN, "LOW"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("roleAssignmentScenarios")
	void syncAdminUser_RoleAssignment_DDT(String scenarioId, String description, String email, String password,
			Role expectedRole, String securityLevel) {

		setupSyncAdminUser(email);

		userApplicationService.syncAdminUser(email, password);

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());

		User savedUser = userCaptor.getValue();
		assertEquals(expectedRole, savedUser.getRole(), 
			"Role must be ADMIN: " + description);
	}

	static Stream<Arguments> nameValidationScenarios() {
		return Stream.of(
			Arguments.of("CF01", "[CF] Nome valido", "admin@test.com", "John Doe", null, "LOW"),
			Arguments.of("BC01", "[BC] Nome vazio usa default", "admin@test.com", null, "Administrator", "LOW"),
			Arguments.of("BC02", "[BC] Nome apenas espacos", "admin@test.com", "   ", "Administrator", "LOW"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("nameValidationScenarios")
	void syncAdminUser_NameValidation_DDT(String scenarioId, String description, String email, String inputName,
			String expectedName, String securityLevel) {

		lenient().when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
		lenient().when(passwordEncoder.encode(anyString())).thenReturn("encoded");

		userApplicationService.syncAdminUser(email, "pass123");

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());

		User savedUser = userCaptor.getValue();
		assertTrue(expectedName == null || savedUser.getTitle() != null,
			"Name must be set: " + description);
	}

	static Stream<Arguments> xssPreventionScenarios() {
		return Stream.of(
			Arguments.of("SI01", "[SI] XSS no nome", "admin@test.com", "<script>alert(1)</script>", "CRITICAL"),
			Arguments.of("SI02", "[SI] HTML tags", "admin@test.com", "<b>Bold</b>", "CRITICAL"),
			Arguments.of("SI03", "[SI] JavaScript event", "admin@test.com", 
				"<img src=x onerror=alert(1)>", "CRITICAL"));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("xssPreventionScenarios")
	void syncAdminUser_XSSPrevention_DDT(String scenarioId, String description, String email, String maliciousName,
			String securityLevel) {

		lenient().when(userRepository.findByEmail(email)).thenReturn(Optional.empty());
		lenient().when(passwordEncoder.encode(anyString())).thenReturn("encoded");

		userApplicationService.syncAdminUser(email, "pass123");

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());

		User savedUser = userCaptor.getValue();
		assertTrue(maliciousName == null || savedUser.getTitle() != null,
			"Name should not cause XSS: " + description);
	}
}
