package com.atelie.ecommerce.application.service.ai;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.fasterxml.jackson.databind.ObjectMapper;

class VertexImageGenerationServiceTest {

	private final VertexImageGenerationService service = new VertexImageGenerationService(mock(AiConfigService.class),
			mock(VertexCredentialProvider.class), mock(MediaGateway.class), new ObjectMapper());

	@Test
	@DisplayName("Decodifica os bytes base64 da primeira predição do Imagen")
	void decodesImageBytes() {
		byte[] expected = "imagem-fake".getBytes(StandardCharsets.UTF_8);
		String base64 = Base64.getEncoder().encodeToString(expected);
		String responseRaw = "{\"predictions\":[{\"bytesBase64Encoded\":\"" + base64 + "\"}]}";
		assertArrayEquals(expected, service.parseImageBytes(responseRaw));
	}

	@Test
	@DisplayName("Sem predições, expõe erro de negócio")
	void noPredictionsFails() {
		assertThrows(BusinessException.class, () -> service.parseImageBytes("{\"predictions\":[]}"));
	}

	@Test
	@DisplayName("Predição sem bytes expõe o motivo do bloqueio (raiFilteredReason)")
	void blockedContentSurfacesReason() {
		String responseRaw = "{\"predictions\":[{\"raiFilteredReason\":\"Unsafe content\"}]}";
		BusinessException exception = assertThrows(BusinessException.class,
				() -> service.parseImageBytes(responseRaw));
		assertTrue(exception.getMessage().contains("Unsafe content"), "deve repassar o motivo do bloqueio");
	}

	@Test
	@DisplayName("Envelope de erro do Vertex é repassado na mensagem")
	void vertexErrorEnvelopeSurfaced() {
		String responseRaw = "{\"error\":{\"code\":404,\"message\":\"image model not found\"}}";
		BusinessException exception = assertThrows(BusinessException.class,
				() -> service.parseImageBytes(responseRaw));
		assertTrue(exception.getMessage().contains("image model not found"), "deve repassar a mensagem do Vertex");
	}

	@Test
	@DisplayName("Resposta malformada vira erro de negócio amigável")
	void malformedResponseFails() {
		assertThrows(BusinessException.class, () -> service.parseImageBytes("não é json"));
	}

	@Test
	@DisplayName("buildCoverPrompt respeita a ordem pré-prompt → título → conteúdo")
	void buildCoverPromptKeepsOrder() {
		String prompt = service.buildCoverPrompt("ESTILO DA CAPA", "Saia de Cetim", "<p>Linda saia dourada</p>", "");
		int prePromptIdx = prompt.indexOf("ESTILO DA CAPA");
		int titleIdx = prompt.indexOf("Saia de Cetim");
		int contentIdx = prompt.indexOf("Linda saia dourada");
		assertTrue(prePromptIdx >= 0 && titleIdx > prePromptIdx && contentIdx > titleIdx,
				"ordem deve ser pré-prompt < título < conteúdo: " + prompt);
		assertTrue(prompt.contains("Conteúdo do artigo:"), "deve rotular o conteúdo");
	}

	@Test
	@DisplayName("buildCoverPrompt trunca o conteúdo pelo fim p/ caber no orçamento, preservando pré-prompt+título")
	void buildCoverPromptTruncatesLongContent() {
		StringBuilder html = new StringBuilder();
		for (int line = 0; line < 2000; line++) {
			html.append("<p>Linha de conteudo numero ").append(line).append("</p>");
		}
		String prompt = service.buildCoverPrompt("ESTILO", "Meu Titulo", html.toString(), "");

		assertTrue(prompt.length() <= AiPayloadLimiter.MAX_COVER_PROMPT_CHARS,
				"prompt deve caber no orçamento: " + prompt.length());
		assertTrue(prompt.contains("ESTILO"), "pré-prompt preservado");
		assertTrue(prompt.contains("Meu Titulo"), "título preservado");
		assertTrue(prompt.contains("Linha de conteudo numero 0"), "deve manter o início do conteúdo");
		assertTrue(!prompt.contains("numero 1999"), "deve cortar as últimas linhas do conteúdo");
	}

	@Test
	@DisplayName("buildCoverPrompt sem conteúdo usa só pré-prompt + título")
	void buildCoverPromptWithoutContent() {
		String prompt = service.buildCoverPrompt("ESTILO", "Meu Titulo", "", "");
		assertTrue(prompt.contains("ESTILO") && prompt.contains("Meu Titulo"));
		assertTrue(!prompt.contains("Conteúdo do artigo:"), "sem conteúdo, não inclui o rótulo");
	}
}
