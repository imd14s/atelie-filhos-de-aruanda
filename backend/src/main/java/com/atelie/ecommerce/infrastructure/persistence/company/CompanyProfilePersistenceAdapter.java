package com.atelie.ecommerce.infrastructure.persistence.company;

import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.company.gateway.CompanyProfileGateway;
import com.atelie.ecommerce.domain.company.model.CompanyAddress;
import com.atelie.ecommerce.domain.company.model.CompanyProfile;
import com.atelie.ecommerce.infrastructure.persistence.company.entity.CompanyProfileEntity;

/**
 * Adaptador JPA do cadastro único da empresa.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CompanyProfilePersistenceAdapter implements CompanyProfileGateway {

	private final JpaCompanyProfileRepository repository;

	/**
	 * Busca o cadastro atual.
	 *
	 * @return cadastro, se existir
	 */
	@Override
	public Optional<CompanyProfile> findCurrent() {
		return repository.findFirstByOrderByCreatedAtAsc().map(CompanyProfilePersistenceAdapter::toDomain);
	}

	/**
	 * Grava o cadastro na linha única.
	 *
	 * @param profile cadastro
	 * @return cadastro gravado
	 */
	@Override
	@Transactional
	public CompanyProfile save(CompanyProfile profile) {
		CompanyProfileEntity entity = repository.findFirstByOrderByCreatedAtAsc().orElseGet(CompanyProfileEntity::new);
		entity.setLegalName(profile.legalName());
		entity.setTradeName(profile.tradeName());
		entity.setCompanyDocument(profile.companyDocument());
		entity.setStateRegistration(profile.stateRegistration());
		entity.setOwnerDocument(profile.ownerDocument());
		CompanyAddress address = profile.safeAddress();
		entity.setStreet(address.street());
		entity.setStreetNumber(address.streetNumber());
		entity.setComplement(address.complement());
		entity.setDistrict(address.district());
		entity.setCityName(address.cityName());
		entity.setCityIbgeCode(address.cityIbgeCode());
		entity.setStateCode(address.stateCode());
		entity.setZipCode(address.zipCode());
		entity.setContactEmail(profile.contactEmail());
		entity.setPhone(profile.phone());
		entity.setWhatsapp(profile.whatsapp());
		entity.setSiteUrl(profile.siteUrl());
		entity.setLogoUrl(profile.logoUrl());
		entity.setInstagramUrl(profile.instagramUrl());
		entity.setTiktokUrl(profile.tiktokUrl());
		entity.setYoutubeUrl(profile.youtubeUrl());
		entity.setMarketplaceUrl(profile.marketplaceUrl());
		return toDomain(repository.saveAndFlush(entity));
	}

	/**
	 * Converte a entidade em modelo.
	 *
	 * @param entity entidade
	 * @return cadastro
	 */
	static CompanyProfile toDomain(CompanyProfileEntity entity) {
		return new CompanyProfile(entity.getProfileId(), entity.getLegalName(), entity.getTradeName(),
				entity.getCompanyDocument(), entity.getStateRegistration(), entity.getOwnerDocument(),
				new CompanyAddress(entity.getStreet(), entity.getStreetNumber(), entity.getComplement(),
						entity.getDistrict(), entity.getCityName(), entity.getCityIbgeCode(), entity.getStateCode(),
						entity.getZipCode()),
				entity.getContactEmail(), entity.getPhone(), entity.getWhatsapp(), entity.getSiteUrl(),
				entity.getLogoUrl(), entity.getInstagramUrl(), entity.getTiktokUrl(), entity.getYoutubeUrl(),
				entity.getMarketplaceUrl(), entity.getUpdatedAt());
	}
}
