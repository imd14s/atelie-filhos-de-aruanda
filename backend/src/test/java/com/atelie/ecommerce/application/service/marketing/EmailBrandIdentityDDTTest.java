package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.domain.company.model.CompanyAddress;
import com.atelie.ecommerce.domain.company.model.CompanyProfile;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;

/**
 * Testes dos e-mails usando os dados do cadastro da empresa (nome, e-mail de
 * atendimento e redes sociais), com os padrões quando o cadastro está vazio.
 */
class EmailBrandIdentityDDTTest {

	/**
	 * Monta um cadastro com nome, e-mail e só Instagram.
	 *
	 * @return cadastro
	 */
	private static CompanyProfile company() {
		return new CompanyProfile(null, "Loja Teste LTDA", "Loja Teste", null, null, null, CompanyAddress.empty(),
				"atendimento@lojateste.com.br", null, null, "https://lojateste.com.br", null,
				"https://instagram.com/lojateste", null, null, null, null);
	}

	@Test
	@DisplayName("B01: layout usa nome, e-mail de atendimento e redes do cadastro")
	void layout_ShouldUseCompanyIdentity() {
		BrandIdentity brand = BrandIdentity.from(company());

		String html = EmailTemplateRenderer.renderLayout("<p>oi</p>", "https://cdn/logo.png", "https://front",
				"https://front/unsubscribe", null, null, brand);

		assertTrue(html.contains("<title>Loja Teste</title>"));
		assertTrue(html.contains("mailto:atendimento@lojateste.com.br"));
		assertTrue(html.contains("Loja Teste. Todos os direitos reservados."));
		assertTrue(html.contains("https://instagram.com/lojateste"));
		assertFalse(html.contains("Filhos de Aruanda"), "nenhum nome fixo quando a empresa está cadastrada");
	}

	@Test
	@DisplayName("B02: campos vazios do cadastro usam os padrões da loja")
	void from_EmptyCompany_ShouldUseDefaults() {
		BrandIdentity brand = BrandIdentity.from(CompanyProfile.empty());

		assertEquals(BrandIdentity.DEFAULT_STORE_NAME, brand.storeName());
		assertEquals(BrandIdentity.DEFAULT_SUPPORT_EMAIL, brand.supportEmail());
		assertEquals(BrandPalette.SOCIAL_INSTAGRAM, brand.instagramUrl());
		assertEquals("https://front", brand.siteOr("https://front/"));
	}

	@Test
	@DisplayName("B03: textos do corpo usam o nome da loja informado nos dados do e-mail")
	void body_ShouldUseStoreNameFromContext() {
		String body = EmailTemplateRenderer.renderBody(AutomationType.USER_VERIFY,
				Map.of(EmailTemplateRenderer.STORE_NAME_KEY, "Loja <Teste>"));

		assertTrue(body.contains("Obrigado por se cadastrar no Loja &lt;Teste&gt;!"), body);
	}
}
