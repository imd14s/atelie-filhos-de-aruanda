package com.atelie.ecommerce.domain.marketing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Gateway para operações de histórico de visualização de produtos. Abstrai a
 * persistência (JPA) da camada de domínio.
 */
public interface ProductViewHistoryGateway {

	/**
	 * Busca o histórico de visualização de produtos de um usuário, ordenado por
	 * data decrescente.
	 *
	 * @param userId
	 *            ID do usuário.
	 * @return Lista de registros de visualização.
	 */
	List<ProductViewHistory> findByUserIdOrderByViewedAtDesc(UUID userId);

	/**
	 * Busca o histórico de visualização de produtos de um usuário de forma
	 * paginada.
	 *
	 * @param userId
	 *            ID do usuário.
	 * @param pageable
	 *            Parâmetros de paginação.
	 * @return Página de registros de visualização.
	 */
	Page<ProductViewHistory> findByUserIdOrderByViewedAtDesc(UUID userId, Pageable pageable);

	/**
	 * Registra uma visualização de produto pelo usuário.
	 *
	 * @param userId
	 *            ID do usuário.
	 * @param productId
	 *            ID do produto visualizado.
	 * @return O registro de visualização salvo.
	 */
	ProductViewHistory saveEntity(UUID userId, UUID productId);

	/**
	 * Limpa todo o histórico de visualização de um usuário.
	 *
	 * @param userId
	 *            ID do usuário.
	 */
	void deleteAllByUserId(UUID userId);
}
