package com.atelie.ecommerce.domain.finance.gateway;

import java.time.LocalDate;
import java.util.List;

import com.atelie.ecommerce.domain.finance.model.SiteOrderSale;
import com.atelie.ecommerce.domain.finance.model.SiteSale;

/**
 * Porta de leitura das vendas pagas do site.
 */
public interface SiteSalesGateway {

	/**
	 * Soma os pedidos pagos no intervalo, agrupados por dia (fuso America/Sao_Paulo).
	 *
	 * @param startDate data inicial (inclusiva)
	 * @param endDate   data final (inclusiva)
	 * @return pontos diários de VGV do site
	 */
	List<SiteSale> findPaidSalesBetween(LocalDate startDate, LocalDate endDate);

	/**
	 * Pedidos pagos no intervalo, com itens, para o lucro real do site.
	 *
	 * @param startDate data inicial (inclusiva)
	 * @param endDate   data final (inclusiva)
	 * @return pedidos pagos em ordem de criação
	 */
	List<SiteOrderSale> findPaidOrdersBetween(LocalDate startDate, LocalDate endDate);
}
