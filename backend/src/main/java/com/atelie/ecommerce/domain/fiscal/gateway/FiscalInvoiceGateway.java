package com.atelie.ecommerce.domain.fiscal.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoice;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceSource;
import com.atelie.ecommerce.domain.fiscal.model.FiscalInvoiceStatus;

/**
 * Porta de persistência das notas fiscais emitidas.
 */
public interface FiscalInvoiceGateway {

	/**
	 * Grava (cria ou atualiza) uma nota.
	 *
	 * @param invoice nota a gravar
	 * @return nota persistida
	 */
	FiscalInvoice save(FiscalInvoice invoice);

	/**
	 * Busca uma nota pelo identificador.
	 *
	 * @param invoiceId identificador
	 * @return nota encontrada ou vazio
	 */
	Optional<FiscalInvoice> findById(UUID invoiceId);

	/**
	 * Lista as notas de uma venda (pedido ou venda manual), mais recentes primeiro.
	 *
	 * @param sourceType      origem
	 * @param sourceReference identificador da origem
	 * @return notas da venda
	 */
	List<FiscalInvoice> findBySource(FiscalInvoiceSource sourceType, String sourceReference);

	/**
	 * Lista notas paginadas, opcionalmente filtrando pela situação.
	 *
	 * @param status   situação (nulo = todas)
	 * @param pageable paginação
	 * @return página de notas, mais recentes primeiro
	 */
	Page<FiscalInvoice> search(FiscalInvoiceStatus status, Pageable pageable);
}
