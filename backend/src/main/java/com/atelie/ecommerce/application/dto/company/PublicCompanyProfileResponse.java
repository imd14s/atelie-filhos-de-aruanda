package com.atelie.ecommerce.application.dto.company;

/**
 * Dados públicos da empresa exibidos na loja (rodapé, contato, políticas, SEO).
 * Não inclui inscrição estadual, CPF do responsável nem endereço completo.
 *
 * @param name            nome da loja
 * @param legalName       razão social
 * @param companyDocument CNPJ
 * @param cityName        cidade
 * @param stateCode       UF
 * @param contactEmail    e-mail de contato
 * @param phone           telefone
 * @param whatsapp        WhatsApp
 * @param siteUrl         site
 * @param logoUrl         logo
 * @param instagramUrl    Instagram
 * @param tiktokUrl       TikTok
 * @param youtubeUrl      YouTube
 * @param marketplaceUrl  marketplace
 */
public record PublicCompanyProfileResponse(String name, String legalName, String companyDocument, String cityName,
		String stateCode, String contactEmail, String phone, String whatsapp, String siteUrl, String logoUrl,
		String instagramUrl, String tiktokUrl, String youtubeUrl, String marketplaceUrl) {
}
