package com.atelie.ecommerce.infrastructure.persistence.product;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.jpa.domain.Specification;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

public class ProductVariantSpecification {

	public static Specification<ProductVariantEntity> filterVariants(String query, UUID categoryId, String stockFilter) {
		return (root, criteriaQuery, criteriaBuilder) -> {
			List<Predicate> predicates = new ArrayList<>();

			// Join com Produto para filtros de categoria e nome do produto
			jakarta.persistence.criteria.Join<ProductVariantEntity, ProductEntity> productJoin = root.join("product");

			if (query != null && !query.isBlank()) {
				List<String> tokens = SearchNormalizer.tokenize(query);
				if (!tokens.isEmpty()) {
					List<Predicate> tokenPredicates = new ArrayList<>();
					for (String token : tokens) {
						String escapedToken = SearchNormalizer.escapeLikePattern(token);
						String searchPattern = "%" + escapedToken + "%";

						// Busca no nome da variante
						jakarta.persistence.criteria.Expression<String> translateVariantName = criteriaBuilder.function("translate",
								String.class, criteriaBuilder.lower(root.get("name")),
								criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS), criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
						Predicate variantNameMatch = criteriaBuilder.like(translateVariantName, searchPattern);

						// Busca no nome do produto pai
						jakarta.persistence.criteria.Expression<String> translateProductName = criteriaBuilder.function("translate",
								String.class, criteriaBuilder.lower(productJoin.get("name")), criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS),
								criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
						Predicate productNameMatch = criteriaBuilder.like(translateProductName, searchPattern);
						
						// Busca na cor da variante
						jakarta.persistence.criteria.Expression<String> translateColor = criteriaBuilder.function("translate",
								String.class, criteriaBuilder.lower(root.get("color")),
								criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS), criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
						Predicate colorMatch = criteriaBuilder.like(translateColor, searchPattern);

						// Busca no tamanho da variante
						jakarta.persistence.criteria.Expression<String> translateSize = criteriaBuilder.function("translate",
								String.class, criteriaBuilder.lower(root.get("size")),
								criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS), criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
						Predicate sizeMatch = criteriaBuilder.like(translateSize, searchPattern);

						// Busca no SKU próprio da variante
						Predicate skuMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("sku")), searchPattern);

						tokenPredicates.add(criteriaBuilder.or(variantNameMatch, productNameMatch, colorMatch, sizeMatch, skuMatch));
					}
					predicates.add(criteriaBuilder.and(tokenPredicates.toArray(new Predicate[0])));
				}
			}

			if (categoryId != null) {
				predicates.add(criteriaBuilder.equal(productJoin.get("category").get("id"), categoryId));
			}

			if (stockFilter != null && !stockFilter.isBlank()) {
				if (stockFilter.equalsIgnoreCase("out")) {
					predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("stock"), 0));
				} else if (stockFilter.equalsIgnoreCase("low")) {
					predicates.add(criteriaBuilder.and(
							criteriaBuilder.greaterThan(root.get("stock"), 0),
							criteriaBuilder.lessThanOrEqualTo(root.get("stock"), 10)
					));
				}
			}

			// Apenas variantes ativas
			predicates.add(criteriaBuilder.equal(root.get("active"), true));

			return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
		};
	}
}
