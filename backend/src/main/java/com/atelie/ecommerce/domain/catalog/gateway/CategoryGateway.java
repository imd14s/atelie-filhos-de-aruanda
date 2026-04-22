package com.atelie.ecommerce.domain.catalog.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.catalog.model.Category;

/** Interface de Gateway para persistência de Categorias. */
public interface CategoryGateway {

	/**
	 * Salva ou atualiza uma categoria.
	 *
	 * @param category
	 *            A categoria no domínio.
	 * @return Categoria salva.
	 */
	Category saveEntity(Category category);

	/**
	 * Busca uma categoria pelo seu ID.
	 *
	 * @param id
	 *            UUID da categoria.
	 * @return Optional da categoria.
	 */
 Optional<Category> findById(UUID identifier);

	/**
	 * Busca uma categoria pelo seu nome exato (ignorando caso).
	 *
	 * @param name
	 *            Nome da categoria.
	 * @return Optional da categoria.
	 */
	Optional<Category> findByName(String name);

	/**
	 * Lista todas as categorias.
	 *
	 * @return Lista de categorias.
	 */
	List<Category> findAll();

	/**
	 * Remove uma categoria pelo seu identificador.
	 *
	 * @param id
	 *            UUID da categoria.
	 */
 void deleteById(UUID identifier);

	/**
	 * Verifica se uma categoria existe.
	 *
	 * @param id
	 *            UUID da categoria.
	 * @return true se existir.
	 */
 boolean existsById(UUID identifier);
}
