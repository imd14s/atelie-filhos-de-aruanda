package com.atelie.ecommerce.domain.outdoor.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.outdoor.model.OutdoorBanner;

/**
 * Porta de persistência dos banners do outdoor. A camada de aplicação depende
 * apenas desta interface, sem conhecer JPA.
 */
public interface OutdoorBannerRepository {

	/**
	 * Lista todos os banners na ordem de exibição do carrossel.
	 *
	 * @return Banners em ordem crescente de posição.
	 */
	List<OutdoorBanner> findAllOrdered();

	/**
	 * Busca um banner pelo identificador.
	 *
	 * @param bannerId
	 *            Id do banner.
	 * @return Banner encontrado ou vazio.
	 */
	Optional<OutdoorBanner> findById(UUID bannerId);

	/**
	 * Grava um banner (criação ou edição).
	 *
	 * @param banner
	 *            Banner a gravar.
	 * @return Banner persistido.
	 */
	OutdoorBanner save(OutdoorBanner banner);

	/**
	 * Grava a lista completa de banners já numerada.
	 *
	 * @param banners
	 *            Banners na ordem desejada.
	 */
	void saveAll(List<OutdoorBanner> banners);

	/**
	 * Remove um banner.
	 *
	 * @param banner
	 *            Banner a remover.
	 */
	void delete(OutdoorBanner banner);
}
