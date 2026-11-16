package com.atelie.ecommerce.infrastructure.persistence.home;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositorio JPA dos destaques da Home.
 */
@Repository
public interface JpaHomeHighlightRepository extends JpaRepository<HomeHighlightEntity, UUID> {

	/**
	 * Lista todos os destaques ordenados pela posicao de exibicao.
	 *
	 * @return Lista de destaques ordenada por {@code position}.
	 */
	List<HomeHighlightEntity> findAllByOrderByPositionAsc();
}
