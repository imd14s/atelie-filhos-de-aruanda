package com.atelie.ecommerce.application.validator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;

/**
 * DDT: domínios aceitos para mídia vêm do site cadastrado na empresa e do
 * endereço do armazenamento, sem domínio da loja fixo no código.
 */
@DisplayName("[DDT] Link de mídia - site da empresa e armazenamento")
class ValidMediaUrlCompanySiteDDTTest {

	private static final String COMPANY_SITE = "https://www.minhaloja.example";
	private static final String STORAGE_URL = "https://media.cdn-loja.example/uploads";

	/**
	 * Cenários: site da empresa, armazenamento, link testado e resultado esperado.
	 *
	 * @return argumentos
	 */
	static Stream<Arguments> scenarios() {
		return Stream.of(
				Arguments.of("MU01: site da empresa", COMPANY_SITE, null, "https://minhaloja.example/img.jpg", true),
				Arguments.of("MU02: subdomínio do site", COMPANY_SITE, null, "https://api.minhaloja.example/a.png",
						true),
				Arguments.of("MU03: host do armazenamento", null, STORAGE_URL,
						"https://media.cdn-loja.example/uploads/a.webp", true),
				Arguments.of("MU04: domínio parecido não passa", COMPANY_SITE, null,
						"https://minhaloja.example.evil.com/a.png", false),
				Arguments.of("MU05: sufixo sem ponto não passa", COMPANY_SITE, null,
						"https://fakeminhaloja.example/a.png", false),
				Arguments.of("MU06: domínio antigo fixo não é mais aceito", null, null,
						"https://ateliefilhosdearuanda.com.br/a.png", false),
				Arguments.of("MU07: empresa sem site mantém serviços fixos", null, null,
						"https://res.cloudinary.com/demo/image/upload/a.jpg", true),
				Arguments.of("MU08: armazenamento mal configurado é ignorado", null, "::invalido::",
						"https://malicious-site.com/a.png", false));
	}

	/**
	 * Valida o link com o site e o armazenamento informados.
	 *
	 * @param label       cenário
	 * @param companySite site cadastrado (pode ser nulo)
	 * @param storageUrl  endereço do armazenamento (pode ser nulo)
	 * @param mediaUrl    link testado
	 * @param expected    resultado esperado
	 */
	@ParameterizedTest(name = "{0}")
	@MethodSource("scenarios")
	void validatesAgainstConfiguredDomains(String label, String companySite, String storageUrl, String mediaUrl,
			boolean expected) {
		BrandIdentityService brandIdentityService = mock(BrandIdentityService.class);
		when(brandIdentityService.current()).thenReturn(new BrandIdentity(BrandIdentity.DEFAULT_STORE_NAME,
				BrandIdentity.DEFAULT_SUPPORT_EMAIL, companySite, null, null, null, null, null, null));
		ValidMediaUrlValidator validator = new ValidMediaUrlValidator();
		validator.setBrandIdentityService(brandIdentityService);
		validator.setStorageBaseUrl(storageUrl);

		assertEquals(expected, validator.isValid(mediaUrl, null), label);
	}
}
