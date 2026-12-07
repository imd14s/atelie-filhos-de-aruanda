package com.atelie.ecommerce.infrastructure.persistence.fiscal;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.atelie.ecommerce.infrastructure.persistence.fiscal.entity.FiscalInvoiceEntity;

/**
 * Repositório JPA das notas fiscais emitidas.
 */
public interface JpaFiscalInvoiceRepository extends JpaRepository<FiscalInvoiceEntity, UUID> {

	/**
	 * Lista as notas de uma venda, mais recentes primeiro.
	 *
	 * @param sourceType      origem
	 * @param sourceReference identificador da origem
	 * @return notas encontradas
	 */
	List<FiscalInvoiceEntity> findBySourceTypeAndSourceReferenceOrderByCreatedAtDesc(String sourceType,
			String sourceReference);

	/**
	 * Lista notas de uma situação.
	 *
	 * @param status   situação
	 * @param pageable paginação
	 * @return página de notas
	 */
	Page<FiscalInvoiceEntity> findByStatus(String status, Pageable pageable);
}
