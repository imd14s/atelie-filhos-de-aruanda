package com.atelie.ecommerce.infrastructure.persistence.outdoor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.outdoor.model.OutdoorBanner;
import com.atelie.ecommerce.domain.outdoor.model.OutdoorLinkType;
import com.atelie.ecommerce.domain.outdoor.repository.OutdoorBannerRepository;

/**
 * Adaptador de persistência dos banners do outdoor. Converte entre o modelo de
 * domínio e a entidade JPA sem vazar detalhes de infraestrutura.
 */
@Component
@RequiredArgsConstructor
public class OutdoorBannerRepositoryAdapter implements OutdoorBannerRepository {

	private final JpaOutdoorBannerRepository jpaRepository;

	@Override
	public List<OutdoorBanner> findAllOrdered() {
		return jpaRepository.findAllByOrderByPositionAsc().stream().map(this::toDomain).toList();
	}

	@Override
	public Optional<OutdoorBanner> findById(UUID bannerId) {
		return jpaRepository.findById(bannerId).map(this::toDomain);
	}

	@Override
	public OutdoorBanner save(OutdoorBanner banner) {
		OutdoorBannerEntity entity = toEntity(banner);
		return toDomain(jpaRepository.save(entity));
	}

	@Override
	public void saveAll(List<OutdoorBanner> banners) {
		jpaRepository.saveAll(banners.stream().map(this::toEntity).toList());
	}

	@Override
	public void delete(OutdoorBanner banner) {
		jpaRepository.deleteById(banner.getId());
	}

	/**
	 * Converte uma entidade JPA para o modelo de domínio.
	 *
	 * @param entity
	 *            Entidade persistida.
	 * @return Banner de domínio.
	 */
	private OutdoorBanner toDomain(OutdoorBannerEntity entity) {
		OutdoorBanner banner = new OutdoorBanner();
		banner.setId(entity.getId());
		banner.setTitle(entity.getTitle());
		banner.setAltText(entity.getAltText());
		banner.setImageDesktopUrl(entity.getImageDesktopUrl());
		banner.setImageMobileUrl(entity.getImageMobileUrl());
		banner.setLinkType(OutdoorLinkType.valueOf(entity.getLinkType()));
		banner.setVariantId(entity.getVariantId());
		banner.setCustomUrl(entity.getCustomUrl());
		banner.setPosition(entity.getPosition());
		banner.setCreatedAt(entity.getCreatedAt());
		banner.setUpdatedAt(entity.getUpdatedAt());
		return banner;
	}

	/**
	 * Converte um banner de domínio para entidade JPA.
	 *
	 * @param banner
	 *            Banner de domínio.
	 * @return Entidade pronta para persistência.
	 */
	private OutdoorBannerEntity toEntity(OutdoorBanner banner) {
		OutdoorBannerEntity entity = new OutdoorBannerEntity();
		entity.setId(banner.getId());
		entity.setTitle(banner.getTitle());
		entity.setAltText(banner.getAltText());
		entity.setImageDesktopUrl(banner.getImageDesktopUrl());
		entity.setImageMobileUrl(banner.getImageMobileUrl());
		entity.setLinkType(banner.getLinkType().name());
		entity.setVariantId(banner.getVariantId());
		entity.setCustomUrl(banner.getCustomUrl());
		entity.setPosition(banner.getPosition());
		entity.setCreatedAt(banner.getCreatedAt());
		entity.setUpdatedAt(banner.getUpdatedAt());
		return entity;
	}
}
