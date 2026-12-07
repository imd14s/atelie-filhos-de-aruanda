package com.atelie.ecommerce.application.service.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.function.BiFunction;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.application.service.config.AiConfigService;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * DDT: os prompts padrão de IA (produto, blog e capa) usam o nome da loja do
 * cadastro da empresa; sem serviço de identidade, usam o nome padrão. Um
 * pré-prompt configurado nunca é alterado.
 */
@DisplayName("[DDT] Prompts de IA - nome da loja da empresa")
class VertexPromptStoreNameDDTTest {

	private static final String COMPANY_NAME = "Loja Cadastrada";

	/**
	 * Cenários: serviço de prompt → função que monta o prompt a partir do
	 * pré-prompt e da identidade.
	 *
	 * @return argumentos (nome do cenário, montador do prompt)
	 */
	static Stream<Arguments> promptBuilders() {
		BiFunction<String, BrandIdentityService, String> product = (prePrompt, brand) -> {
			VertexProductContentService service = new VertexProductContentService(mock(AiConfigService.class),
					mock(VertexCredentialProvider.class), new ObjectMapper());
			service.setBrandIdentityService(brand);
			return service.buildPrompt(prePrompt, "Título", "", "");
		};
		BiFunction<String, BrandIdentityService, String> blog = (prePrompt, brand) -> {
			VertexBlogContentService service = new VertexBlogContentService(mock(AiConfigService.class),
					mock(VertexCredentialProvider.class), new ObjectMapper());
			service.setBrandIdentityService(brand);
			return service.buildPrompt(prePrompt, "Título", "", "");
		};
		BiFunction<String, BrandIdentityService, String> cover = (prePrompt, brand) -> {
			VertexImageGenerationService service = new VertexImageGenerationService(mock(AiConfigService.class),
					mock(VertexCredentialProvider.class), mock(MediaGateway.class), new ObjectMapper());
			service.setBrandIdentityService(brand);
			return service.buildCoverPrompt(prePrompt, "Título", "", "");
		};
		return Stream.of(Arguments.of("produto", product), Arguments.of("blog", blog), Arguments.of("capa", cover));
	}

	/**
	 * PS01: sem pré-prompt, o prompt padrão traz o nome cadastrado na empresa.
	 *
	 * @param label   serviço
	 * @param builder montador do prompt
	 */
	@ParameterizedTest(name = "PS01 {0}: prompt padrão usa o nome da empresa")
	@MethodSource("promptBuilders")
	void defaultPromptUsesCompanyName(String label, BiFunction<String, BrandIdentityService, String> builder) {
		String prompt = builder.apply("", brandService());

		assertTrue(prompt.contains(COMPANY_NAME), label);
		assertFalse(prompt.contains(BrandIdentity.DEFAULT_STORE_NAME), label);
	}

	/**
	 * PS02: sem serviço de identidade, o prompt padrão mantém o nome padrão.
	 *
	 * @param label   serviço
	 * @param builder montador do prompt
	 */
	@ParameterizedTest(name = "PS02 {0}: sem empresa usa o nome padrão")
	@MethodSource("promptBuilders")
	void defaultPromptFallsBackToDefaultName(String label, BiFunction<String, BrandIdentityService, String> builder) {
		assertTrue(builder.apply(null, null).contains(BrandIdentity.DEFAULT_STORE_NAME), label);
	}

	/**
	 * PS03: pré-prompt configurado é usado como está, sem nome injetado.
	 *
	 * @param label   serviço
	 * @param builder montador do prompt
	 */
	@ParameterizedTest(name = "PS03 {0}: pré-prompt configurado não é alterado")
	@MethodSource("promptBuilders")
	void configuredPrePromptIsKept(String label, BiFunction<String, BrandIdentityService, String> builder) {
		String prompt = builder.apply("REGRAS PRÓPRIAS", brandService());

		assertTrue(prompt.startsWith("REGRAS PRÓPRIAS"), label);
		assertFalse(prompt.contains(COMPANY_NAME), label);
	}

	/**
	 * Serviço de identidade com o nome cadastrado.
	 *
	 * @return serviço simulado
	 */
	private static BrandIdentityService brandService() {
		BrandIdentityService service = mock(BrandIdentityService.class);
		when(service.current()).thenReturn(new BrandIdentity(COMPANY_NAME, "contato@cadastrada.example", null, null,
				null, null, null, null, null));
		return service;
	}
}
