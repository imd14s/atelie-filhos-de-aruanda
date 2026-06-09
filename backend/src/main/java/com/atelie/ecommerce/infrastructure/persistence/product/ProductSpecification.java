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

			Join<ProductEntity, ProductVariantEntity> variantsJoin = null;

			if ((query != null && !query.isBlank()) || (stockFilter != null && !stockFilter.isBlank())) {
				// Se temos filtro de estoque, precisamos de um INNER JOIN para garantir que o produto tenha ao menos uma variante válida
				JoinType joinType = (stockFilter != null && !stockFilter.isBlank()) ? JoinType.INNER : JoinType.LEFT;
				variantsJoin = root.join("variants", joinType);
			}

			if (query != null && !query.isBlank()) {
				List<String> tokens = SearchNormalizer.tokenize(query);
				if (!tokens.isEmpty()) {
					List<Predicate> tokenPredicates = new ArrayList<>();
					for (String token : tokens) {
String escapedToken = SearchNormalizer.escapeLikePattern(token);
			String searchPattern = "%" + escapedToken + "%";

			jakarta.persistence.criteria.Expression<String> translateVariantName = criteriaBuilder.function("translate", String.class, criteriaBuilder.lower(variantsJoin.get("title")), criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS), criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
			Predicate variantNameMatch = criteriaBuilder.like(translateVariantName, searchPattern);

			jakarta.persistence.criteria.Expression<String> translateColor = criteriaBuilder.function("translate", String.class, criteriaBuilder.lower(variantsJoin.get("color")), criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS), criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
			Predicate colorMatch = criteriaBuilder.like(translateColor, searchPattern);

			jakarta.persistence.criteria.Expression<String> translateSize = criteriaBuilder.function("translate", String.class, criteriaBuilder.lower(variantsJoin.get("size")), criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS), criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
			Predicate sizeMatch = criteriaBuilder.like(translateSize, searchPattern);

			Predicate skuMatch = criteriaBuilder.like(criteriaBuilder.lower(variantsJoin.get("sku")), searchPattern);

			Predicate nameMatch = criteriaBuilder.or(variantNameMatch, colorMatch, sizeMatch, skuMatch);
			tokenPredicates.add(nameMatch);
					}
					predicates.add(criteriaBuilder.and(tokenPredicates.toArray(new Predicate[0])));
				}
			}

			if (categoryId != null) {
				predicates.add(criteriaBuilder.equal(root.get("category").get("id"), categoryId));
			}

			if (stockFilter != null && !stockFilter.isBlank()) {
				// Apenas produtos com ao menos uma variante ativa contam para filtros de estoque
				predicates.add(criteriaBuilder.equal(variantsJoin.get("active"), true));

				if (stockFilter.equalsIgnoreCase("out")) {
					predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("stock"), 0));
				} else if (stockFilter.equalsIgnoreCase("low")) {
					predicates.add(criteriaBuilder.and(
							criteriaBuilder.greaterThan(root.get("stock"), 0),
							criteriaBuilder.lessThanOrEqualTo(root.get("stock"), 10)
					));
				}
			}
			
			// Por padrão, admin vê tudo, mas podemos filtrar aqui se necessário. 
			// Como o Dashboard Admin é o principal consumidor, vamos manter a visibilidade total 
			// mas garantir que os filtros de estoque sejam precisos.

			return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
		};
	}
	public static Specification<ProductEntity> fullTextFallback(String term, UUID categoryId) {
		return (root, criteriaQuery, criteriaBuilder) -> {
			criteriaQuery.distinct(true);
			List<Predicate> predicates = new ArrayList<>();

			if (term != null && !term.isBlank()) {
				Join<ProductEntity, ProductVariantEntity> variantsJoin = root.join("variants", JoinType.LEFT);
				String pattern = "%" + SearchNormalizer.normalize(term).toLowerCase() + "%";
				
				// Normalização de acentos no DB usando function translate se disponível, ou LIKE simples como fallback
				Predicate titleMatch = criteriaBuilder.like(
						criteriaBuilder.lower(root.get("title")), pattern);
				
				Predicate variantTitleMatch = criteriaBuilder.like(
						criteriaBuilder.lower(variantsJoin.get("title")), pattern);
				
				Predicate colorMatch = criteriaBuilder.like(
						criteriaBuilder.lower(variantsJoin.get("color")), pattern);
				
				Predicate sizeMatch = criteriaBuilder.like(
						criteriaBuilder.lower(variantsJoin.get("size")), pattern);
				
				Predicate skuMatch = criteriaBuilder.like(
						criteriaBuilder.lower(variantsJoin.get("sku")), pattern);

				predicates.add(criteriaBuilder.or(titleMatch, variantTitleMatch, colorMatch, sizeMatch, skuMatch));
			}

			if (categoryId != null) {
				predicates.add(criteriaBuilder.equal(root.get("category").get("id"), categoryId));
			}

			return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
		};
	}
}
