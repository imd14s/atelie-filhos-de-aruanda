package com.atelie.ecommerce.domain.catalog.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.domain.catalog.model.ProductVariant;

/**
 * Porto (Port) para Gestão de Variantes de Produto.
 */
public interface ProductVariantGateway {

	/**
	 * Busca uma variante pelo seu ID.
	 *
	 * @param identifier
	 *            Id da variante.
	 * @return Variante encontrada ou vazio.
	 */
	Optional<ProductVariant> findById(UUID identifier);

	/**
	 * Busca varias variantes pelos seus ids, ja com a midia carregada.
	 *
	 * @param variantIds
	 *            Ids das variantes a carregar.
	 * @return Lista com as variantes encontradas (na ordem do banco).
	 */
	List<ProductVariant> findAllByIds(List<UUID> variantIds);
}
