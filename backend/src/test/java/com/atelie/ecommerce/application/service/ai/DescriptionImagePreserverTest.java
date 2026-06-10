package com.atelie.ecommerce.application.service.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DescriptionImagePreserverTest {

	@Test
	@DisplayName("Sem imagem: extrai texto puro e lista vazia")
	void noImage() {
		DescriptionImagePreserver.Extracted extracted = DescriptionImagePreserver
				.toModelInput("<p>Saia de cetim <b>roxa</b></p>");
		assertEquals("Saia de cetim roxa", extracted.text());
		assertTrue(extracted.imageTags().isEmpty());
	}

	@Test
	@DisplayName("Uma imagem: vira placeholder no texto e é guardada")
	void singleImage() {
		String html = "<p>Antes</p><img src=\"http://x/y.webp\" alt=\"capa\"><p>Depois</p>";
		DescriptionImagePreserver.Extracted extracted = DescriptionImagePreserver.toModelInput(html);
		assertEquals(1, extracted.imageTags().size());
		assertTrue(extracted.text().contains("[[IMAGEM_1]]"));
		assertFalse(extracted.text().contains("<img"));
	}

	@Test
	@DisplayName("Round-trip: restore reinjeta a tag original no marcador preservado")
	void roundTrip() {
		String html = "Intro <img src=\"a.webp\"> meio <img src=\"b.webp\"> fim";
		DescriptionImagePreserver.Extracted extracted = DescriptionImagePreserver.toModelInput(html);
		// IA devolve o texto reescrito MANTENDO os marcadores.
		String generated = "Texto novo [[IMAGEM_1]] melhorado [[IMAGEM_2]] final";
		String restored = DescriptionImagePreserver.restore(generated, extracted.imageTags());
		assertTrue(restored.contains("<img src=\"a.webp\">"));
		assertTrue(restored.contains("<img src=\"b.webp\">"));
		assertFalse(restored.contains("[[IMAGEM_"));
	}

	@Test
	@DisplayName("IA descartou o marcador: a imagem é anexada ao fim (nunca se perde)")
	void droppedPlaceholderIsAppended() {
		var tags = DescriptionImagePreserver.toModelInput("x <img src=\"a.webp\"> y").imageTags();
		String restored = DescriptionImagePreserver.restore("Texto sem marcador", tags);
		assertTrue(restored.contains("<img src=\"a.webp\">"), "a imagem deve ser preservada mesmo sem o marcador");
	}

	@Test
	@DisplayName("Entrada nula/vazia não quebra")
	void nullSafe() {
		DescriptionImagePreserver.Extracted extracted = DescriptionImagePreserver.toModelInput(null);
		assertEquals("", extracted.text());
		assertTrue(extracted.imageTags().isEmpty());
		assertEquals("", DescriptionImagePreserver.restore(null, java.util.List.of()));
	}
}
