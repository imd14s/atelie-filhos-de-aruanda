package com.atelie.ecommerce.application.service.catalog.feed;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.service.company.BrandIdentity;
import com.atelie.ecommerce.application.service.company.BrandIdentityService;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

/**
 * DDT: o feed do Google Shopping usa nome e site cadastrados na empresa; o que
 * estiver vazio na empresa vem do application.yml.
 */
@DisplayName("[DDT] Google Shopping feed - identidade da empresa")
class GoogleShoppingFeedCompanyIdentityDDTTest {

	private static final String YML_NAME = "Loja do YML";
	private static final String YML_SITE = "https://yml.example.com";
	private static final String VARIANT_SLUG = "vela-branca";

	/**
	 * Cenários: identidade da empresa → nome, site esperados e valores que não podem aparecer.
	 *
	 * @return argumentos (identidade, nome esperado, site esperado, texto proibido)
	 */
	static Stream<Arguments> scenarios() {
		BrandIdentity filled = new BrandIdentity("Loja Cadastrada", "contato@cadastrada.example", "https://cadastrada.example/",
				null, null, null, null, null, null);
		BrandIdentity onlySite = new BrandIdentity(BrandIdentity.DEFAULT_STORE_NAME, BrandIdentity.DEFAULT_SUPPORT_EMAIL,
				"https://site-novo.example", null, null, null, null, null, null);
		return Stream.of(
				Arguments.of("CI01: empresa preenchida vence o yml", filled, "Loja Cadastrada",
						"https://cadastrada.example", YML_NAME),
				Arguments.of("CI02: empresa sem nome usa o nome do yml", onlySite, YML_NAME, "https://site-novo.example",
						YML_SITE),
				Arguments.of("CI03: empresa vazia mantém o yml", BrandIdentity.defaults(), YML_NAME, YML_SITE,
						"Loja Cadastrada"));
	}

	/**
	 * Gera o feed com a identidade informada e confere nome, marca, site e links.
	 *
	 * @param label         nome do cenário
	 * @param identity      identidade da empresa
	 * @param expectedName  nome/marca esperados
	 * @param expectedSite  site esperado (sem barra final)
	 * @param forbiddenText texto que não pode aparecer no feed
	 */
	@ParameterizedTest(name = "{0}")
	@MethodSource("scenarios")
	void feedUsesCompanyIdentity(String label, BrandIdentity identity, String expectedName, String expectedSite,
			String forbiddenText) {
		ProductGateway productGateway = mock(ProductGateway.class);
		when(productGateway.findByActiveTrue(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(product())));
		BrandIdentityService brandIdentityService = mock(BrandIdentityService.class);
		when(brandIdentityService.current()).thenReturn(identity);

		GoogleShoppingFeedServiceImpl service = new GoogleShoppingFeedServiceImpl(productGateway, ymlProperties());
		service.setBrandIdentityService(brandIdentityService);
		String feed = service.generateFeed();

		assertTrue(feed.contains("<title>" + expectedName + "</title>"), label);
		assertTrue(feed.contains("<g:brand>" + expectedName + "</g:brand>"), label);
		assertTrue(feed.contains("<link>" + expectedSite + "</link>"), label);
		assertTrue(feed.contains(expectedSite + "/produto/" + VARIANT_SLUG), label);
		assertFalse(feed.contains(forbiddenText), label);
	}

	/**
	 * Propriedades do yml usadas como reserva.
	 *
	 * @return propriedades do feed
	 */
	private static GoogleShoppingFeedProperties ymlProperties() {
		GoogleShoppingFeedProperties properties = new GoogleShoppingFeedProperties();
		properties.setBaseUrl(YML_SITE);
		properties.setBrand(YML_NAME);
		properties.setStoreName(YML_NAME);
		properties.setStoreDescription("Descrição");
		properties.setDefaultCategoryId("5144");
		return properties;
	}

	/**
	 * Produto ativo com uma variante ativa.
	 *
	 * @return produto
	 */
	private static Product product() {
		UUID productId = UUID.randomUUID();
		ProductVariant variant = ProductVariant.builder().id(UUID.randomUUID()).productId(productId).title("Vela")
				.slug(VARIANT_SLUG).description("Vela branca").price(new BigDecimal("10.00")).stock(5).sku("VELA-1")
				.active(true).isMain(true).imageUrl("https://cdn.example.com/vela.jpg").build();
		return Product.builder().id(productId).title("Vela").active(true).variants(List.of(variant)).build();
	}
}
