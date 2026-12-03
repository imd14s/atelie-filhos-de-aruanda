package com.atelie.ecommerce.infrastructure.persistence.outdoor;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositório Spring Data dos banners do outdoor.
 */
public interface JpaOutdoorBannerRepository extends JpaRepository<OutdoorBannerEntity, UUID> {

	/**
	 * Lista os banners na ordem de exibição do carrossel.
	 *
	 * @return Banners ordenados pela posição.
	 */
	List<OutdoorBannerEntity> findAllByOrderByPositionAsc();
}
