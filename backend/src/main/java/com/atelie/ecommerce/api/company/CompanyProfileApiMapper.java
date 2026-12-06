package com.atelie.ecommerce.api.company;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.application.dto.company.CompanyAddressPayload;
import com.atelie.ecommerce.application.dto.company.CompanyProfilePayload;
import com.atelie.ecommerce.application.dto.company.PublicCompanyProfileResponse;
import com.atelie.ecommerce.domain.company.model.CompanyAddress;
import com.atelie.ecommerce.domain.company.model.CompanyProfile;

/**
 * Converte o cadastro da empresa entre a API e o domínio.
 */
@Component
public class CompanyProfileApiMapper {

	/**
	 * Converte o cadastro em resposta do painel.
	 *
	 * @param profile cadastro
	 * @return resposta
	 */
	public CompanyProfilePayload toPayload(CompanyProfile profile) {
		CompanyAddress address = profile.safeAddress();
		return new CompanyProfilePayload(profile.legalName(), profile.tradeName(), profile.companyDocument(),
				profile.stateRegistration(), profile.ownerDocument(),
				new CompanyAddressPayload(address.street(), address.streetNumber(), address.complement(),
						address.district(), address.cityName(), address.cityIbgeCode(), address.stateCode(),
						address.zipCode()),
				profile.contactEmail(), profile.phone(), profile.whatsapp(), profile.siteUrl(), profile.logoUrl(),
				profile.instagramUrl(), profile.tiktokUrl(), profile.youtubeUrl(), profile.marketplaceUrl(),
				profile.updatedAt() == null ? null : profile.updatedAt().toString());
	}

	/**
	 * Converte o pedido do painel em cadastro.
	 *
	 * @param payload pedido
	 * @return cadastro
	 */
	public CompanyProfile toDomain(CompanyProfilePayload payload) {
		CompanyAddressPayload address = payload.address();
		CompanyAddress domainAddress = address == null ? CompanyAddress.empty()
				: new CompanyAddress(address.street(), address.streetNumber(), address.complement(),
						address.district(), address.cityName(), address.cityIbgeCode(), address.stateCode(),
						address.zipCode());
		return new CompanyProfile(null, payload.legalName(), payload.tradeName(), payload.companyDocument(),
				payload.stateRegistration(), payload.ownerDocument(), domainAddress, payload.contactEmail(),
				payload.phone(), payload.whatsapp(), payload.siteUrl(), payload.logoUrl(), payload.instagramUrl(),
				payload.tiktokUrl(), payload.youtubeUrl(), payload.marketplaceUrl(), null);
	}

	/**
	 * Converte o cadastro nos dados públicos (sem IE, CPF e endereço completo).
	 *
	 * @param profile cadastro
	 * @return dados públicos
	 */
	public PublicCompanyProfileResponse toPublic(CompanyProfile profile) {
		CompanyAddress address = profile.safeAddress();
		return new PublicCompanyProfileResponse(profile.displayName(), profile.legalName(),
				profile.companyDocument(), address.cityName(), address.stateCode(), profile.contactEmail(),
				profile.phone(), profile.whatsapp(), profile.siteUrl(), profile.logoUrl(), profile.instagramUrl(),
				profile.tiktokUrl(), profile.youtubeUrl(), profile.marketplaceUrl());
	}
}
