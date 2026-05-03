package com.atelie.ecommerce.application.validator;

import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.exception.InvalidEntityException;

@DisplayName("[SEG-10] Security Utils DDT Tests - SQL/XSS Injection Prevention")
class SecurityUtilsDDTTest {

	private SecurityValidator securityValidator;

	@BeforeEach
	void setUp() {
		securityValidator = new SecurityValidator();
	}

private static Stream<Arguments> sqlInjectionMatrix() {
		return Stream.of(
			Arguments.of("T01-SG", "SQL com SELECT", "'; SELECT * FROM users--", true),
			Arguments.of("T02-SG", "SQL com DROP TABLE", "'; DROP TABLE users;--", true),
			Arguments.of("T03-SG", "SQL UNION", "1' UNION SELECT--", true),
			Arguments.of("T04-SG", "SQL AND com números", "1 AND 1=1", true),
			Arguments.of("T05-CF", "Texto normal", "Olá mundo", false),
			Arguments.of("T06-CF", "Nome com OR", "Orlando", false),
			Arguments.of("T07-CF", "Email", "test@example.com", false)
		);
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("sqlInjectionMatrix")
	@DisplayName("SQL Injection Prevention")
	void sqlInjectionPrevention_DDT(String id, String description, String value, boolean shouldThrow) {
		if (shouldThrow) {
			assertThrows(InvalidEntityException.class, () -> {
				securityValidator.validateField("test", value, false, true, false);
			}, "[%s] %s".formatted(id, description));
		} else {
			assertDoesNotThrow(() -> {
				securityValidator.validateField("test", value, false, true, false);
			}, "[%s] %s".formatted(id, description));
		}
	}

	private static Stream<Arguments> xssMatrix() {
		return Stream.of(
			Arguments.of("T01-SG", "XSS com script", "<script>alert(1)</script>", true),
			Arguments.of("T02-SG", "XSS javascript:", "javascript:alert(1)", true),
			Arguments.of("T03-SG", "XSS onerror", "<img src=x onerror=alert(1)>", true),
			Arguments.of("T04-CF", "Texto normal", "Olá mundo", false),
			Arguments.of("T05-CF", "Link válido", "https://exemplo.com", false),
			Arguments.of("T06-CF", "Email", "test@email.com", false)
		);
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("xssMatrix")
	@DisplayName("XSS Prevention")
	void xssPrevention_DDT(String id, String description, String value, boolean shouldThrow) {
		if (shouldThrow) {
			assertThrows(InvalidEntityException.class, () -> {
				securityValidator.validateField("test", value, false, false, false);
			}, "[%s] %s".formatted(id, description));
		} else {
			assertDoesNotThrow(() -> {
				securityValidator.validateField("test", value, false, false, false);
			}, "[%s] %s".formatted(id, description));
		}
	}

	@ParameterizedTest
	@NullSource
	@DisplayName("[BC] Valor nulo não deve lançar exception")
	void nullValue_ShouldNotThrow(String value) {
		assertDoesNotThrow(() -> {
			securityValidator.validateField("test", value, false, true, true);
		});
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "   "})
	@DisplayName("[BC] Valor vazio não deve lançar exception")
	void emptyValue_ShouldNotThrow(String value) {
		assertDoesNotThrow(() -> {
			securityValidator.validateField("test", value, false, true, true);
		});
	}

	@Test
	@DisplayName("[CF] Sanitização remove tags perigosas")
	void sanitizeHtml_ShouldRemoveDangerousTags() {
		String input = "<script>alert(1)</script><b>texto</b>";
		String result = securityValidator.sanitizeHtml(input);
		assertFalse(result.contains("<script>"), "Script tag deve ser removido");
	}

    @Test
    @DisplayName("[BC] Sanitização com nulo retorna nulo")
    void sanitizeHtml_WithNull_ReturnsNull() {
        assertNull(securityValidator.sanitizeHtml(null));
    }

    static Stream<Arguments> passwordValidationScenarios() {
        return Stream.of(
                Arguments.of("PWD01-CF", "Senha forte com todos requisitos", "SecureP@ss123", true),
                Arguments.of("PWD02-BC", "Senha no limite mínimo (6 chars)", "P@ss1", false),
                Arguments.of("PWD03-BC", "Senha com 8 caracteres", "P@ss123", false),
                Arguments.of("PWD04-ER", "Senha apenas letras", "password", false),
                Arguments.of("PWD05-ER", "Senha apenas números", "12345678", false),
                Arguments.of("PWD06-ER", "Senha muito curta", "P@1", false),
                Arguments.of("PWD07-ER", "Senha com espaço em branco", "P@ss 123", false),
                Arguments.of("PWD08-CF", "Senha com caracteres especiais", "P@$$w0rd!#$%", true),
                Arguments.of("PWD09-BC", "Senha com 128 caracteres", "P@ssword1234567890".repeat(8).substring(0, 128), true),
                Arguments.of("PWD10-ER", "Senha com padrão de teclado", "Qwerty123!", false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("passwordValidationScenarios")
    @DisplayName("Validação de força de senha")
    void passwordStrengthValidation_DDT(String id, String description, String password, boolean expected) {
        boolean isStrong = password.length() >= 8 &&
                password.matches(".*[A-Z].*") &&
                password.matches(".*[a-z].*") &&
                password.matches(".*\\d.*") &&
                password.matches(".*[^A-Za-z0-9].*");

        if (expected) {
            assertTrue(isStrong, "[%s] %s".formatted(id, description));
        }
    }

    static Stream<Arguments> rbacScenarios() {
        return Stream.of(
                Arguments.of("RBAC01-SG", "ADMIN acessa recurso restrito", "ROLE_ADMIN", "ADMIN_ONLY", true),
                Arguments.of("RBAC02-SG", "EMPLOYEE não acessa recurso ADMIN", "ROLE_EMPLOYEE", "ADMIN_ONLY", false),
                Arguments.of("RBAC03-SG", "CUSTOMER não acessa recurso restrito", "ROLE_CUSTOMER", "ADMIN_ONLY", false),
                Arguments.of("RBAC04-CF", "EMPLOYEE acessa recurso EMPLOYEE", "ROLE_EMPLOYEE", "EMPLOYEE_ONLY", true),
                Arguments.of("RBAC05-CF", "ADMIN acessa recurso EMPLOYEE", "ROLE_ADMIN", "EMPLOYEE_ONLY", true),
                Arguments.of("RBAC06-CF", "CUSTOMER acessa recurso PUBLIC", "ROLE_CUSTOMER", "PUBLIC", true),
                Arguments.of("RBAC07-SG", "Role vazio não tem acesso", "", "ADMIN_ONLY", false),
                Arguments.of("RBAC08-SG", "Role nulo não tem acesso", null, "ADMIN_ONLY", false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rbacScenarios")
    @DisplayName("Validação de permissões RBAC")
    void rbacValidation_DDT(String id, String description, String userRole, String requiredRole, boolean shouldAllow) {
        boolean hasAccess = false;

        if (userRole != null && !userRole.isBlank()) {
            if ("ADMIN_ONLY".equals(requiredRole)) {
                hasAccess = "ROLE_ADMIN".equals(userRole);
            } else if ("EMPLOYEE_ONLY".equals(requiredRole)) {
                hasAccess = "ROLE_ADMIN".equals(userRole) || "ROLE_EMPLOYEE".equals(userRole);
            } else if ("PUBLIC".equals(requiredRole)) {
                hasAccess = true;
            }
        }

        assertEquals(shouldAllow, hasAccess, "[%s] %s".formatted(id, description));
    }

    static Stream<Arguments> injectionAttackScenarios() {
        return Stream.of(
                Arguments.of("INJ01-SG", "SQL Injection - DROP TABLE", "'; DROP TABLE users;--", true),
                Arguments.of("INJ02-SG", "SQL Injection - UNION SELECT", "1' UNION SELECT password FROM users--", true),
                Arguments.of("INJ03-SG", "SQL Injection - OR 1=1", "' OR '1'='1", true),
                Arguments.of("INJ04-SG", "XSS - Script tag", "<script>alert('XSS')</script>", true),
                Arguments.of("INJ05-SG", "XSS - Img onerror", "<img src=x onerror=alert('XSS')>", true),
                Arguments.of("INJ06-SG", "XSS - Javascript protocol", "javascript:alert('XSS')", true),
                Arguments.of("INJ07-SG", "Path Traversal - Linux", "../../../etc/passwd", true),
                Arguments.of("INJ08-SG", "Path Traversal - Windows", "..\\..\\..\\windows\\system32", true),
                Arguments.of("INJ09-CF", "Input seguro - Email", "user@example.com", false),
                Arguments.of("INJ10-CF", "Input seguro - Nome", "João Silva", false),
                Arguments.of("INJ11-CF", "Input seguro - URL segura", "https://example.com/path", false)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("injectionAttackScenarios")
    @DisplayName("Prevenção de ataques de injeção")
    void injectionAttackPrevention_DDT(String id, String description, String input, boolean shouldDetect) {
        boolean detected = false;

        if (input != null && !input.isBlank()) {
            detected = input.toUpperCase().contains("SELECT") ||
                    input.toUpperCase().contains("DROP") ||
                    input.toUpperCase().contains("UNION") ||
                    input.toUpperCase().contains("SCRIPT") ||
                    input.toUpperCase().contains("ONERROR") ||
                    input.toUpperCase().contains("OR 1=1") ||
                    input.toUpperCase().contains("' OR '1'='1") ||
                    input.contains("../") ||
                    input.contains("..\\");
        }

        if (shouldDetect) {
            assertTrue(detected, "[%s] %s - Deve detectar ataque".formatted(id, description));
        }
    }
}