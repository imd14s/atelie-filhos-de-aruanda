package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.ExpenseEntity;

/**
 * Repositório JPA das despesas operacionais.
 */
@Repository
public interface JpaExpenseRepository
		extends JpaRepository<ExpenseEntity, UUID>, JpaSpecificationExecutor<ExpenseEntity> {

	/**
	 * Busca as despesas de um intervalo de datas em ordem cronológica.
	 *
	 * @param startDate data inicial (inclusiva)
	 * @param endDate   data final (inclusiva)
	 * @return despesas do intervalo
	 */
	List<ExpenseEntity> findByExpenseDateBetweenOrderByExpenseDateAsc(LocalDate startDate, LocalDate endDate);

	/**
	 * Verifica se existe despesa vinculada a uma origem.
	 *
	 * @param originId identificador da origem
	 * @return verdadeiro quando há vínculo
	 */
	@Query("SELECT COUNT(expense) > 0 FROM ExpenseEntity expense WHERE expense.origin.originId = :originId")
	boolean existsByOriginId(@Param("originId") UUID originId);
}
