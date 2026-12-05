package com.atelie.ecommerce.domain.finance.gateway;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.finance.model.ManualSale;

/**
 * Porta de persistência das vendas manuais.
 */
public interface ManualSaleGateway {

	/**
	 * Busca vendas aplicando período, origem e texto do produto.
	 *
	 * @param startDate data inicial (inclusiva) ou nula
	 * @param endDate   data final (inclusiva) ou nula
	 * @param originId  origem exata ou nula
	 * @param query     trecho de título ou SKU ou nulo
	 * @param pageable  paginação e ordenação
	 * @return página de vendas encontradas
	 */
	Page<ManualSale> search(LocalDate startDate, LocalDate endDate, UUID originId, String query, Pageable pageable);

	/**
	 * Busca uma venda pelo identificador.
	 *
	 * @param id identificador da venda
	 * @return venda encontrada, se existir
	 */
	Optional<ManualSale> findById(UUID id);

	/**
	 * Busca todas as vendas de um intervalo de datas, ordenadas por data.
	 *
	 * @param startDate data inicial (inclusiva)
	 * @param endDate   data final (inclusiva)
	 * @return vendas do intervalo
	 */
	List<ManualSale> findByDateBetween(LocalDate startDate, LocalDate endDate);

	/**
	 * Persiste uma venda (criação ou atualização).
	 *
	 * @param sale dados da venda
	 * @return venda persistida com identificador
	 */
	ManualSale save(ManualSale sale);

	/**
	 * Remove uma venda pelo identificador.
	 *
	 * @param id identificador da venda
	 */
	void deleteById(UUID id);

	/**
	 * Verifica se existe venda vinculada a uma origem.
	 *
	 * @param originId identificador da origem
	 * @return verdadeiro quando há vínculo
	 */
	boolean existsByOriginId(UUID originId);
}
