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
}