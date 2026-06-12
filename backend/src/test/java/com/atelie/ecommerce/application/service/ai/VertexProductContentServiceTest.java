package com.atelie.ecommerce.application.service.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;

class VertexProductContentServiceTest {

	private final VertexProductContentService service = new VertexProductContentService(mock(AiConfigService.class),
			mock(VertexCredentialProvider.class), new ObjectMapper());

	@Test
	@DisplayName("Parseia a resposta estruturada do Vertex em {title, description}")
	void parsesStructuredResponse() {
		String responseRaw = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\""
				+ "{\\\"title\\\":\\\"Saia Roxa\\\",\\\"description\\\":\\\"Linda saia\\\"}\"}]}}]}";
		VertexProductContentService.GeneratedContent content = service.parseVertexResponse(responseRaw);
		assertEquals("Saia Roxa", content.title());
		assertEquals("Linda saia", content.description());
	}

	@Test
	@DisplayName("Descrição vazia na resposta é tratada como erro de negócio")
	void emptyDescriptionFails() {
		String responseRaw = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\""
				+ "{\\\"title\\\":\\\"T\\\",\\\"description\\\":\\\"\\\"}\"}]}}]}";
		assertThrows(BusinessException.class, () -> service.parseVertexResponse(responseRaw));
	}

	@Test
	@DisplayName("Título vazio na resposta é tratado como erro de negócio")
	void emptyTitleFails() {
		String responseRaw = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\""
				+ "{\\\"title\\\":\\\"\\\",\\\"description\\\":\\\"Linda saia\\\"}\"}]}}]}";
		assertThrows(BusinessException.class, () -> service.parseVertexResponse(responseRaw));
	}

	@Test
	@DisplayName("Resposta malformada vira erro de negócio amigável")
	void malformedResponseFails() {
		assertThrows(BusinessException.class, () -> service.parseVertexResponse("não é json"));
	}

	@Test
	@DisplayName("finishReason=MAX_TOKENS sem texto expõe o motivo e a resposta crua")
	void maxTokensWithoutTextSurfacesReason() {
		String responseRaw = "{\"candidates\":[{\"finishReason\":\"MAX_TOKENS\",\"content\":{\"parts\":[]}}]}";
		BusinessException exception = assertThrows(BusinessException.class,
				() -> service.parseVertexResponse(responseRaw));
		assertTrue(exception.getMessage().contains("MAX_TOKENS"), "deve citar o finishReason");
		assertTrue(exception.getMessage().contains("Resposta:"), "deve incluir a resposta crua");
	}

	@Test
	@DisplayName("Envelope de erro do Vertex é repassado na mensagem")
	void vertexErrorEnvelopeSurfaced() {
		String responseRaw = "{\"error\":{\"code\":404,\"message\":\"model not found\"}}";
		BusinessException exception = assertThrows(BusinessException.class,
				() -> service.parseVertexResponse(responseRaw));
		assertTrue(exception.getMessage().contains("model not found"), "deve repassar a mensagem do Vertex");
	}

	@Test
	@DisplayName("Texto puro com quebras vira parágrafos HTML")
	void plainTextBecomesParagraphs() {
		String html = service.ensureHtmlParagraphs("Primeiro parágrafo.\n\nSegundo parágrafo.\nMesma linha quebrada.");
		assertEquals("<p>Primeiro parágrafo.</p><p>Segundo parágrafo.<br>Mesma linha quebrada.</p>", html);
	}

	@Test
	@DisplayName("Descrição que já é HTML não é reembrulhada")
	void existingHtmlIsPreserved() {
		String original = "<p>Já formatado</p><ul><li>item</li></ul>";
		assertEquals(original, service.ensureHtmlParagraphs(original));
	}

	@Test
	@DisplayName("buildPrompt NÃO instrui marcadores [[IMAGEM_n]] e força reescrever o título")
	void buildPromptNoMarkersForcesTitleRewrite() {
		String prompt = service.buildPrompt("REGRAS DA MARCA", "Saia Roxa", "Descrição antiga", "");
		assertFalse(prompt.contains("[[IMAGEM"), "não deve injetar marcadores de imagem");
		assertFalse(prompt.contains("IMAGEM_n"), "não deve mencionar IMAGEM_n");
		assertTrue(prompt.toLowerCase().contains("reescreva") && prompt.toLowerCase().contains("título"),
				"deve forçar reescrever o título: " + prompt);
	}
}
