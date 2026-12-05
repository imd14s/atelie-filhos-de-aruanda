package com.atelie.ecommerce.domain.finance.gateway;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.finance.model.Expense;

/**
 * Porta de persistência das despesas operacionais.
 */
public interface ExpenseGateway {

	/**
	 * Busca despesas aplicando período, origem e texto do motivo.
	 *
	 * @param startDate data inicial (inclusiva) ou nula
	 * @param endDate   data final (inclusiva) ou nula
	 * @param originId  origem exata ou nula
	 * @param query     trecho do motivo ou nulo
	 * @param pageable  paginação e ordenação
	 * @return página de despesas encontradas
	 */
	Page<Expense> search(LocalDate startDate, LocalDate endDate, UUID originId, String query, Pageable pageable);

	/**
	 * Busca uma despesa pelo identificador.
	 *
	 * @param id identificador da despesa
	 * @return despesa encontrada, se existir
	 */
	Optional<Expense> findById(UUID id);

	/**
	 * Busca todas as despesas de um intervalo de datas.
	 *
	 * @param startDate data inicial (inclusiva)
	 * @param endDate   data final (inclusiva)
	 * @return despesas do intervalo
	 */
	List<Expense> findByDateBetween(LocalDate startDate, LocalDate endDate);

	/**
	 * Persiste uma despesa (criação ou atualização).
	 *
	 * @param expense dados da despesa
	 * @return despesa persistida com identificador
	 */
	Expense save(Expense expense);

	/**
	 * Remove uma despesa pelo identificador.
	 *
	 * @param id identificador da despesa
	 */
	void deleteById(UUID id);

	/**
	 * Verifica se existe despesa vinculada a uma origem.
	 *
	 * @param originId identificador da origem
	 * @return verdadeiro quando há vínculo
	 */
	boolean existsByOriginId(UUID originId);
}
