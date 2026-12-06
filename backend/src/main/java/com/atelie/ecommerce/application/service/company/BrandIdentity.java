package com.atelie.ecommerce.application.service.company;

import com.atelie.ecommerce.domain.company.model.CompanyProfile;

/**
 * Identidade pública da loja usada em e-mails e textos: nome, contato, site,
 * logo e redes sociais. Montada a partir do cadastro da empresa; campos não
 * preenchidos usam os valores padrão da loja.
 *
 * @param storeName      nome exibido
 * @param supportEmail   e-mail de atendimento
 * @param siteUrl        site (pode ser nulo: usa o endereço configurado do front)
 * @param logoUrl        logo (pode ser nulo: usa /logo.png do site)
 * @param whatsapp       WhatsApp (somente dígitos, pode ser nulo)
 * @param instagramUrl   Instagram
 * @param tiktokUrl      TikTok
 * @param youtubeUrl     YouTube
 * @param marketplaceUrl marketplace
 */
public record BrandIdentity(String storeName, String supportEmail, String siteUrl, String logoUrl, String whatsapp,
		String instagramUrl, String tiktokUrl, String youtubeUrl, String marketplaceUrl) {

	/** Nome usado enquanto o cadastro da empresa não tem nome. */
	public static final String DEFAULT_STORE_NAME = "Ateliê Filhos de Aruanda";
	/** E-mail usado enquanto o cadastro da empresa não tem e-mail. */
	public static final String DEFAULT_SUPPORT_EMAIL = "mundodearuanda@gmail.com";
	/** Instagram padrão. */
	public static final String DEFAULT_INSTAGRAM = "https://www.instagram.com/atelie_filhosdearuanda/";
	/** TikTok padrão. */
	public static final String DEFAULT_TIKTOK = "https://www.tiktok.com/@atelie_filhos_de_aruanda";
	/** YouTube padrão. */
	public static final String DEFAULT_YOUTUBE = "https://www.youtube.com/@MundodeAruanda";
	/** Marketplace padrão. */
	public static final String DEFAULT_MARKETPLACE = "https://lista.mercadolivre.com.br/_CustId_53072959";

	/**
	 * Identidade padrão (cadastro da empresa vazio).
	 *
	 * @return identidade padrão
	 */
	public static BrandIdentity defaults() {
		return new BrandIdentity(DEFAULT_STORE_NAME, DEFAULT_SUPPORT_EMAIL, null, null, null, DEFAULT_INSTAGRAM,
				DEFAULT_TIKTOK, DEFAULT_YOUTUBE, DEFAULT_MARKETPLACE);
	}

	/**
	 * Monta a identidade a partir do cadastro da empresa, campo a campo, com os
	 * padrões no que estiver vazio.
	 *
	 * @param company cadastro da empresa (pode ser nulo)
	 * @return identidade
	 */
	public static BrandIdentity from(CompanyProfile company) {
		BrandIdentity fallback = defaults();
		if (company == null) {
			return fallback;
		}
		return new BrandIdentity(orDefault(company.displayName(), fallback.storeName()),
				orDefault(company.contactEmail(), fallback.supportEmail()), blankToNull(company.siteUrl()),
				blankToNull(company.logoUrl()), blankToNull(company.whatsapp()),
				orDefault(company.instagramUrl(), fallback.instagramUrl()),
				orDefault(company.tiktokUrl(), fallback.tiktokUrl()),
				orDefault(company.youtubeUrl(), fallback.youtubeUrl()),
				orDefault(company.marketplaceUrl(), fallback.marketplaceUrl()));
	}

	/**
	 * Site da loja, ou o endereço informado quando o cadastro não tem site.
	 *
	 * @param configuredFrontendUrl endereço configurado do front
	 * @return site sem barra final
	 */
	public String siteOr(String configuredFrontendUrl) {
		String chosen = siteUrl != null ? siteUrl : configuredFrontendUrl;
		return chosen == null ? null : chosen.replaceAll("/+$", "");
	}

	/**
	 * Valor preenchido ou o padrão.
	 *
	 * @param value    valor
	 * @param fallback padrão
	 * @return valor resultante
	 */
	private static String orDefault(String value, String fallback) {
		return value == null || value.isBlank() ? fallback : value;
	}

	/**
	 * Texto vazio vira nulo.
	 *
	 * @param value texto
	 * @return texto ou nulo
	 */
	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}
}
