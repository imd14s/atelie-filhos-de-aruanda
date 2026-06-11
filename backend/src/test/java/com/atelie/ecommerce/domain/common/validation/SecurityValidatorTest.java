package com.atelie.ecommerce.domain.common.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SecurityValidatorTest {

	private final SecurityValidator validator = new SecurityValidator();

	@Test
	@DisplayName("sanitizeHtml não insere \\n entre os blocos (sem pretty-print)")
	void sanitizeHtmlIsCompact() {
		String result = validator.sanitizeHtml("<p>a</p><p>b</p>");
		assertFalse(result.contains("\n"), "saída não pode conter quebras de linha que a store dobraria");
		assertEquals("<p>a</p><p>b</p>", result);
	}

	@Test
	@DisplayName("sanitizeHtml preserva formatação básica e remove <script>")
	void sanitizeHtmlKeepsBasicAndStripsScript() {
		String result = validator.sanitizeHtml("<p>Olá <strong>mundo</strong></p><script>alert(1)</script>");
		assertTrue(result.contains("<strong>mundo</strong>"), "mantém formatação básica");
		assertFalse(result.toLowerCase().contains("<script"), "remove script");
		assertFalse(result.contains("\n"), "continua compacto");
	}

	@Test
	@DisplayName("sanitizeHtml de null retorna null")
	void sanitizeHtmlNull() {
		assertNull(validator.sanitizeHtml(null));
	}
}
