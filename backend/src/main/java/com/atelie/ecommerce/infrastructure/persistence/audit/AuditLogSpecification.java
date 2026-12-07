package com.atelie.ecommerce.infrastructure.persistence.audit;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import com.atelie.ecommerce.domain.audit.model.AuditAction;
import com.atelie.ecommerce.infrastructure.persistence.audit.entity.AuditLogEntity;

/**
 * Filtros dinâmicos da listagem de auditoria.
 *
 * <p>
 * Só adiciona à consulta os filtros efetivamente informados. Isso evita enviar
 * parâmetros nulos sem tipo ao PostgreSQL, que os interpretava como
 * {@code bytea} e quebrava qualquer filtro com
 * {@code function lower(bytea) does not exist}.
 * </p>
 */
public final class AuditLogSpecification {

	private AuditLogSpecification() {
	}

	/**
	 * Monta a especificação com os filtros informados.
	 *
	 * @param action      ação exata ou nula (ignorada quando nula)
	 * @param startDate   instante inicial inclusivo ou nulo
	 * @param endDate     instante final inclusivo ou nulo
	 * @param resource    trecho do recurso (sem diferenciar maiúsculas) ou nulo
	 * @param performedBy trecho do nome ou e-mail do autor (sem diferenciar
	 *                    maiúsculas) ou nulo
	 * @return especificação pronta para consulta
	 */
	public static Specification<AuditLogEntity> withFilters(AuditAction action, Instant startDate, Instant endDate,
			String resource, String performedBy) {
		return (root, criteriaQuery, criteriaBuilder) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (action != null) {
				predicates.add(criteriaBuilder.equal(root.get("action"), action));
			}
			if (startDate != null) {
				predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("timestamp"), startDate));
			}
			if (endDate != null) {
				predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("timestamp"), endDate));
			}
			if (hasText(resource)) {
				predicates.add(criteriaBuilder.like(criteriaBuilder.lower(root.get("resource").as(String.class)),
						toPattern(resource)));
			}
			if (hasText(performedBy)) {
				String pattern = toPattern(performedBy);
				Predicate byName = criteriaBuilder.like(
						criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("performedByUserName"), "")), pattern);
				Predicate byEmail = criteriaBuilder.like(
						criteriaBuilder.lower(criteriaBuilder.coalesce(root.get("performedByUserEmail"), "")),
						pattern);
				predicates.add(criteriaBuilder.or(byName, byEmail));
			}
			return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
		};
	}

	/**
	 * Verifica se o filtro textual tem conteúdo útil.
	 *
	 * @param value texto informado
	 * @return {@code true} quando há texto além de espaços
	 */
	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}

	/**
	 * Converte o texto em padrão LIKE de busca parcial, em minúsculas.
	 *
	 * @param value texto informado
	 * @return padrão {@code %texto%}
	 */
	private static String toPattern(String value) {
		return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
	}
}
