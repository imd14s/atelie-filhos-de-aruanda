package com.atelie.ecommerce.application.dto.company;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

/**
 * Cadastro da empresa no painel (entrada e saída).
 *
 * @param legalName         razão social
 * @param tradeName         nome da loja
 * @param companyDocument   CNPJ
 * @param stateRegistration inscrição estadual
 * @param ownerDocument     CPF do responsável
 * @param address           endereço
 * @param contactEmail      e-mail de contato
 * @param phone             telefone
 * @param whatsapp          WhatsApp
 * @param siteUrl           site
 * @param logoUrl           logo
 * @param instagramUrl      Instagram
 * @param tiktokUrl         TikTok
 * @param youtubeUrl        YouTube
 * @param marketplaceUrl    marketplace
 * @param updatedAt         última alteração (ISO-8601, só leitura)
 */
public record CompanyProfilePayload(
		@Size(max = 60, message = "Razão social com no máximo 60 caracteres") String legalName,
		@Size(max = 60, message = "Nome da loja com no máximo 60 caracteres") String tradeName,
		@Size(max = 20, message = "CNPJ inválido") String companyDocument,
		@Size(max = 20, message = "Inscrição estadual inválida") String stateRegistration,
		@Size(max = 16, message = "CPF inválido") String ownerDocument, @Valid CompanyAddressPayload address,
		@Size(max = 120, message = "E-mail com no máximo 120 caracteres") String contactEmail,
		@Size(max = 20, message = "Telefone inválido") String phone,
		@Size(max = 20, message = "WhatsApp inválido") String whatsapp,
		@Size(max = 255, message = "Site com no máximo 255 caracteres") String siteUrl,
		@Size(max = 500, message = "Logo com no máximo 500 caracteres") String logoUrl,
		@Size(max = 255, message = "Instagram com no máximo 255 caracteres") String instagramUrl,
		@Size(max = 255, message = "TikTok com no máximo 255 caracteres") String tiktokUrl,
		@Size(max = 255, message = "YouTube com no máximo 255 caracteres") String youtubeUrl,
		@Size(max = 255, message = "Marketplace com no máximo 255 caracteres") String marketplaceUrl,
		String updatedAt) {
}
