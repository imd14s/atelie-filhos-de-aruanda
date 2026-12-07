package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.finance.gateway.SiteSalesGateway;
import com.atelie.ecommerce.domain.finance.model.SiteOrderSale;
import com.atelie.ecommerce.domain.finance.model.SiteSale;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;

/**
 * Adaptador de leitura do VGV do site a partir dos pedidos pagos.
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SiteSalesPersistenceAdapter implements SiteSalesGateway {

	private static final ZoneId SAO_PAULO_ZONE = ZoneId.of("America/Sao_Paulo");

	private final JpaOrderRepository orderRepository;

	@Override
	public List<SiteSale> findPaidSalesBetween(LocalDate startDate, LocalDate endDate) {
		OffsetDateTime rangeStart = startDate.atStartOfDay(SAO_PAULO_ZONE).toOffsetDateTime();
		OffsetDateTime rangeEnd = endDate.plusDays(1).atStartOfDay(SAO_PAULO_ZONE).toOffsetDateTime();

		Map<LocalDate, BigDecimal> totalsByDay = new LinkedHashMap<>();
		for (Object[] rowData : orderRepository.findPaidSalesBetween(rangeStart, rangeEnd)) {
			if (rowData == null || rowData.length < 2 || rowData[0] == null) {
				continue;
			}
			OffsetDateTime createdAt = (OffsetDateTime) rowData[0];
			BigDecimal amount = rowData[1] == null ? BigDecimal.ZERO : (BigDecimal) rowData[1];
			LocalDate currentDay = createdAt.atZoneSameInstant(SAO_PAULO_ZONE).toLocalDate();
			totalsByDay.merge(currentDay, amount, BigDecimal::add);
		}

		List<SiteSale> result = new ArrayList<>();
		totalsByDay.forEach((currentDay, amount) -> result.add(new SiteSale(currentDay, amount)));
		return result;
	}

	/**
	 * Pedidos pagos no intervalo, agrupando os itens de cada pedido.
	 *
	 * @param startDate data inicial (inclusiva)
	 * @param endDate   data final (inclusiva)
	 * @return pedidos pagos com itens
	 */
	@Override
	public List<SiteOrderSale> findPaidOrdersBetween(LocalDate startDate, LocalDate endDate) {
		OffsetDateTime rangeStart = startDate.atStartOfDay(SAO_PAULO_ZONE).toOffsetDateTime();
		OffsetDateTime rangeEnd = endDate.plusDays(1).atStartOfDay(SAO_PAULO_ZONE).toOffsetDateTime();
		Map<UUID, SiteOrderSale> orders = new LinkedHashMap<>();
		for (Object[] rowData : orderRepository.findPaidOrderItemsBetween(rangeStart, rangeEnd)) {
			if (rowData == null || rowData.length < 6 || rowData[0] == null || rowData[1] == null) {
				continue;
			}
			UUID orderId = (UUID) rowData[0];
			OffsetDateTime createdAt = (OffsetDateTime) rowData[1];
			SiteOrderSale order = orders.computeIfAbsent(orderId, orderKey -> new SiteOrderSale(orderKey, createdAt,
					createdAt.atZoneSameInstant(SAO_PAULO_ZONE).toLocalDate(), (BigDecimal) rowData[2],
					(BigDecimal) rowData[3], new ArrayList<>()));
			int quantity = rowData[5] == null ? 0 : ((Number) rowData[5]).intValue();
			order.items().add(new SiteOrderSale.Item((UUID) rowData[4], quantity));
		}
		return new ArrayList<>(orders.values());
	}
}
