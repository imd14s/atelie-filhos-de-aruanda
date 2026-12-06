package com.atelie.ecommerce.domain.company.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Cadastro único da empresa: identidade, endereço, contato e presença online.
 * Fonte única para frete, nota fiscal, e-mails, loja e SEO.
 *
 * @param id                identificador
 * @param legalName         razão social (como no cartão CNPJ)
 * @param tradeName         nome da loja (fantasia)
 * @param companyDocument   CNPJ (14 dígitos)
 * @param stateRegistration inscrição estadual (vazia = isento)
 * @param ownerDocument     CPF do responsável (11 dígitos)
 * @param address           endereço
 * @param contactEmail      e-mail de contato com clientes
 * @param phone             telefone (somente dígitos)
 * @param whatsapp          WhatsApp (somente dígitos)
 * @param siteUrl           endereço do site
 * @param logoUrl           endereço da logo
 * @param instagramUrl      Instagram
 * @param tiktokUrl         TikTok
 * @param youtubeUrl        YouTube
 * @param marketplaceUrl    loja em marketplace (ex.: Mercado Livre)
 * @param updatedAt         última alteração
 */
public record CompanyProfile(UUID id, String legalName, String tradeName, String companyDocument,
		String stateRegistration, String ownerDocument, CompanyAddress address, String contactEmail, String phone,
		String whatsapp, String siteUrl, String logoUrl, String instagramUrl, String tiktokUrl, String youtubeUrl,
		String marketplaceUrl, OffsetDateTime updatedAt) {

	/**
	 * Cadastro vazio (loja recém-instalada).
	 *
	 * @return cadastro sem dados
	 */
	public static CompanyProfile empty() {
		return new CompanyProfile(null, null, null, null, null, null, CompanyAddress.empty(), null, null, null, null,
				null, null, null, null, null, null);
	}

	/**
	 * Nome exibido ao público: nome da loja ou, na falta, a razão social.
	 *
	 * @return nome de exibição (pode ser nulo)
	 */
	public String displayName() {
		return tradeName != null && !tradeName.isBlank() ? tradeName : legalName;
	}

	/**
	 * Endereço nunca nulo.
	 *
	 * @return endereço
	 */
	public CompanyAddress safeAddress() {
		return address == null ? CompanyAddress.empty() : address;
	}
}
