package com.atelie.ecommerce.application.service.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AiPayloadLimiterTest {

	@Test
	@DisplayName("Mantém o texto quando dentro do limite")
	void withinLimit() {
		assertEquals("abc", AiPayloadLimiter.limit("  abc  ", 10));
	}

	@Test
	@DisplayName("Trunca preservando o início quando excede")
	void truncates() {
		String longText = "x".repeat(7000);
		assertEquals(AiPayloadLimiter.MAX_DESCRIPTION_CHARS, AiPayloadLimiter.limitDescription(longText).length());
	}

	@Test
	@DisplayName("Título e instrução extra respeitam seus tetos")
	void titleAndExtraCapped() {
		assertTrue(AiPayloadLimiter.limitTitle("t".repeat(500)).length() <= AiPayloadLimiter.MAX_TITLE_CHARS);
		assertTrue(AiPayloadLimiter.limitExtra("e".repeat(2000)).length() <= AiPayloadLimiter.MAX_EXTRA_CHARS);
	}

	@Test
	@DisplayName("Entrada nula vira string vazia")
	void nullSafe() {
		assertEquals("", AiPayloadLimiter.limit(null, 100));
	}
}
