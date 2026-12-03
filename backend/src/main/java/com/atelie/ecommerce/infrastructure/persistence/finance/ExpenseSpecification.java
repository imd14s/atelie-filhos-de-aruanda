package com.atelie.ecommerce.infrastructure.persistence.finance;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import com.atelie.ecommerce.infrastructure.persistence.finance.entity.ExpenseEntity;

/**
 * Filtros dinâmicos da listagem de despesas.
 */
public final class ExpenseSpecification {

	private ExpenseSpecification() {
	}

	/**
	 * Monta a especificação com os filtros informados.
	 *
	 * @param startDate data inicial (inclusiva) ou nula
	 * @param endDate   data final (inclusiva) ou nula
	 * @param originId  origem exata ou nula
	 * @param query     trecho do motivo ou nulo
	 * @return especificação pronta para consulta
	 */
	public static Specification<ExpenseEntity> withFilters(LocalDate startDate, LocalDate endDate, UUID originId,
			String query) {
		return (root, criteriaQuery, criteriaBuilder) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (startDate != null) {
				predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("expenseDate"), startDate));
			}
			if (endDate != null) {
				predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("expenseDate"), endDate));
			}
			if (originId != null) {
				predicates.add(criteriaBuilder.equal(root.get("origin").get("originId"), originId));
			}
			if (query != null && !query.isBlank()) {
				String pattern = "%" + query.trim().toLowerCase() + "%";
				predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("reason")), pattern));
			}
			return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
		};
	}
}
