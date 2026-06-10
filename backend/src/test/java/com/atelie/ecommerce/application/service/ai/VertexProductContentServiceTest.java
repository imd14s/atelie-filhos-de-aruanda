package com.atelie.ecommerce.application.service.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
}
