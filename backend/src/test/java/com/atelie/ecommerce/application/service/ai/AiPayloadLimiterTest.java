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

	@Test
	@DisplayName("htmlToText converte blocos/br em linhas e remove as tags")
	void htmlToTextKeepsLines() {
		String html = "<p>Primeiro</p><p>Segundo<br>quebra</p><ul><li>item</li></ul>";
		assertEquals("Primeiro\nSegundo\nquebra\nitem", AiPayloadLimiter.htmlToText(html));
	}

	@Test
	@DisplayName("htmlToText decodifica entidades básicas e é nulo-seguro")
	void htmlToTextDecodesEntities() {
		assertEquals("Axé & Fé", AiPayloadLimiter.htmlToText("<p>Axé &amp; Fé</p>"));
		assertEquals("", AiPayloadLimiter.htmlToText(null));
	}

	@Test
	@DisplayName("trimTrailingLinesToBudget corta as ÚLTIMAS linhas até caber, preservando o início")
	void trimsTrailingLines() {
		String text = "linha1\nlinha2\nlinha3\nlinha4";
		// Orçamento que cabe linha1+linha2 (6+1+6=13) mas não a linha3.
		String result = AiPayloadLimiter.trimTrailingLinesToBudget(text, 13);
		assertEquals("linha1\nlinha2", result);
		assertTrue(result.length() <= 13);
	}

	@Test
	@DisplayName("trimTrailingLinesToBudget mantém o texto curto intacto")
	void trimKeepsShortText() {
		assertEquals("oi\ntudo", AiPayloadLimiter.trimTrailingLinesToBudget("oi\ntudo", 100));
	}

	@Test
	@DisplayName("trimTrailingLinesToBudget corta a 1ª linha quando ela sozinha já estoura")
	void trimsFirstLineWhenTooLong() {
		String result = AiPayloadLimiter.trimTrailingLinesToBudget("x".repeat(50) + "\nresto", 10);
		assertEquals(10, result.length());
	}
}
