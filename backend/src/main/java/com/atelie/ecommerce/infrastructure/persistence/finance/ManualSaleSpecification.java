package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.ManualSaleEntity;

/**
 * Filtros dinâmicos da listagem de vendas manuais.
 */
public final class ManualSaleSpecification {

	private ManualSaleSpecification() {
	}

	/**
	 * Monta a especificação com os filtros informados.
	 *
	 * @param startDate data inicial (inclusiva) ou nula
	 * @param endDate   data final (inclusiva) ou nula
	 * @param originId  origem exata ou nula
	 * @param query     trecho de título/SKU ou nulo
	 * @return especificação pronta para consulta
	 */
	public static Specification<ManualSaleEntity> withFilters(LocalDate startDate, LocalDate endDate, java.util.UUID originId,
			String query) {
		return (root, criteriaQuery, criteriaBuilder) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (startDate != null) {
				predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("saleDate"), startDate));
			}
			if (endDate != null) {
				predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("saleDate"), endDate));
			}
			if (originId != null) {
				predicates.add(criteriaBuilder.equal(root.get("origin").get("originId"), originId));
			}
			if (query != null && !query.isBlank()) {
				String pattern = "%" + query.trim().toLowerCase() + "%";
				Predicate byTitle = criteriaBuilder.like(criteriaBuilder.lower(root.get("productTitle")), pattern);
				Predicate bySku = criteriaBuilder.like(criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("productSku"), "")),
						pattern);
				predicates.add(criteriaBuilder.or(byTitle, bySku));
			}
			return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
		};
	}
}
