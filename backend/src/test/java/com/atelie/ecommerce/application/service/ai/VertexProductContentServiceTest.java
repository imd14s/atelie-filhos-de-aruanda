package com.atelie.ecommerce.application.service.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
