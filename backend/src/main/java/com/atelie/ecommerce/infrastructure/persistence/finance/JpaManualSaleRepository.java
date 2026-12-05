package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.ManualSaleEntity;

/**
 * Repositório JPA das vendas manuais.
 */
@Repository
public interface JpaManualSaleRepository
		extends JpaRepository<ManualSaleEntity, UUID>, JpaSpecificationExecutor<ManualSaleEntity> {

	/**
	 * Busca as vendas de um intervalo de datas em ordem cronológica.
	 *
	 * @param startDate data inicial (inclusiva)
	 * @param endDate   data final (inclusiva)
	 * @return vendas do intervalo
	 */
	List<ManualSaleEntity> findBySaleDateBetweenOrderBySaleDateAsc(LocalDate startDate, LocalDate endDate);

	/**
	 * Verifica se existe venda vinculada a uma origem.
	 *
	 * @param originId identificador da origem
	 * @return verdadeiro quando há vínculo
	 */
	@Query("SELECT COUNT(sale) > 0 FROM ManualSaleEntity sale WHERE sale.origin.originId = :originId")
	boolean existsByOriginId(@Param("originId") UUID originId);
}
