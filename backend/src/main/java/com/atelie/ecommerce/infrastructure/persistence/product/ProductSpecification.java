package com.atelie.ecommerce.infrastructure.persistence.product;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

public class ProductSpecification {

	public static Specification<ProductEntity> filterProducts(String query, UUID categoryId, String stockFilter) {
		return (root, criteriaQuery, criteriaBuilder) -> {
			criteriaQuery.distinct(true);

			List<Predicate> predicates = new ArrayList<>();
			predicates.add(criteriaBuilder.isTrue(root.get("active")));

			Join<ProductEntity, ProductVariantEntity> variantsJoin = root.join("variants", JoinType.INNER);

			if (query != null && !query.isBlank()) {
				List<String> tokens = SearchNormalizer.tokenize(query);
				if (!tokens.isEmpty()) {
					List<Predicate> tokenPredicates = new ArrayList<>();
					for (String token : tokens) {
						String escapedToken = SearchNormalizer.escapeLikePattern(token);
						String searchPattern = "%" + escapedToken + "%";

						jakarta.persistence.criteria.Expression<String> translateVariantName = criteriaBuilder.function("translate",
								String.class, criteriaBuilder.lower(variantsJoin.get("name")),
								criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS), criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
						Predicate variantNameMatch = criteriaBuilder.like(translateVariantName, searchPattern);

						jakarta.persistence.criteria.Expression<String> translateProductName = criteriaBuilder.function("translate",
								String.class, criteriaBuilder.lower(root.get("name")), criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS),
								criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
						Predicate productNameMatch = criteriaBuilder.like(translateProductName, searchPattern);

						Predicate nameMatch = criteriaBuilder.or(variantNameMatch, productNameMatch);
						tokenPredicates.add(nameMatch);
					}
					predicates.add(criteriaBuilder.and(tokenPredicates.toArray(new Predicate[0])));
				}
			}

			if (categoryId != null) {
				predicates.add(criteriaBuilder.equal(root.get("category").get("id"), categoryId));
			}

			if (stockFilter != null && !stockFilter.isBlank()) {
				Predicate isMainVariant = criteriaBuilder.isTrue(variantsJoin.get("isMain"));

				if (stockFilter.equalsIgnoreCase("out")) {
					predicates.add(criteriaBuilder.and(isMainVariant, criteriaBuilder.lessThanOrEqualTo(variantsJoin.get("stock"), 0)));
				} else if (stockFilter.equalsIgnoreCase("low")) {
					predicates.add(criteriaBuilder.and(isMainVariant, criteriaBuilder.greaterThan(variantsJoin.get("stock"), 0),
							criteriaBuilder.lessThanOrEqualTo(variantsJoin.get("stock"), 10)));
				}
			}

			return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
		};
	}
}
