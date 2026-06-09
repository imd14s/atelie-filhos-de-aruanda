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
				tokens = tokens.stream().filter(token -> token.length() >= 3).toList();
				if (tokens.isEmpty()) {
					predicates.add(criteriaBuilder.equal(criteriaBuilder.literal(1), criteriaBuilder.literal(0)));
				} else {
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

			Predicate nameMatch = criteriaBuilder.or(variantNameMatch, colorMatch, sizeMatch);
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
	/**
	 * Builds the storefront (header) search specification.
	 *
	 * <p>
	 * The query is tokenized and, for every token, matched as an accent-insensitive
	 * substring against the variant title, color OR size. Tokens are combined with
	 * AND, so "saia preta" requires a variant whose title/color/size contains
	 * "saia" AND another (or the same) field containing "preta". A trailing plural
	 * "s" is stripped from each token so "saias" finds "saia". Single-character
	 * tokens are accepted to support header autocomplete.
	 * </p>
	 *
	 * @param term
	 *            raw search term typed by the customer; null/blank matches nothing
	 *            on its own but still honors the category filter
	 * @param categoryId
	 *            optional category to restrict results
	 * @return specification matching products whose variants satisfy every token
	 */
	public static Specification<ProductEntity> storefrontSearch(String term, UUID categoryId) {
		return (root, criteriaQuery, criteriaBuilder) -> {
			criteriaQuery.distinct(true);
			List<Predicate> predicates = new ArrayList<>();

			if (term != null && !term.isBlank()) {
				List<String> tokens = SearchNormalizer.tokenize(term);
				if (tokens.isEmpty()) {
					// Query só com stop words (ex.: "a", "de"): no header isso ainda deve
					// buscar, então usamos a tokenização que preserva stop words.
					tokens = SearchNormalizer.tokenizeAll(term);
				}
				if (tokens.isEmpty()) {
					// Nada utilizável: não retorna nada.
					predicates.add(criteriaBuilder.equal(criteriaBuilder.literal(1), criteriaBuilder.literal(0)));
				} else {
					Join<ProductEntity, ProductVariantEntity> variantsJoin = root.join("variants", JoinType.INNER);
					List<Predicate> tokenPredicates = new ArrayList<>();
					for (String token : tokens) {
						String stem = stripPluralSuffix(token);
						String pattern = "%" + SearchNormalizer.escapeLikePattern(stem) + "%";

						Predicate titleMatch = accentInsensitiveLike(criteriaBuilder, variantsJoin.get("title"),
								pattern);
						Predicate colorMatch = accentInsensitiveLike(criteriaBuilder, variantsJoin.get("color"),
								pattern);
						Predicate sizeMatch = accentInsensitiveLike(criteriaBuilder, variantsJoin.get("size"), pattern);

						tokenPredicates.add(criteriaBuilder.or(titleMatch, colorMatch, sizeMatch));
					}
					predicates.add(criteriaBuilder.and(tokenPredicates.toArray(new Predicate[0])));
				}
			}

			if (categoryId != null) {
				predicates.add(criteriaBuilder.equal(root.get("category").get("id"), categoryId));
			}

			return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
		};
	}

	/**
	 * Strips a single trailing plural "s" from a token to bridge PT-BR plurals
	 * (e.g. "saias" -> "saia"). Tokens with a single character are left untouched
	 * so a lone "s" still searches for "s".
	 *
	 * @param token
	 *            normalized token
	 * @return token without its trailing plural "s", or the original token
	 */
	private static String stripPluralSuffix(String token) {
		if (token.length() > 1 && token.endsWith("s")) {
			return token.substring(0, token.length() - 1);
		}
		return token;
	}

	/**
	 * Builds an accent-insensitive, case-insensitive LIKE predicate over a string
	 * column using SQL translate() to fold diacritics before matching.
	 *
	 * @param criteriaBuilder
	 *            JPA criteria builder
	 * @param column
	 *            string expression to match against
	 * @param pattern
	 *            LIKE pattern already normalized (lowercase, no accents)
	 * @return predicate that is true when the folded column matches the pattern
	 */
	private static Predicate accentInsensitiveLike(jakarta.persistence.criteria.CriteriaBuilder criteriaBuilder,
			jakarta.persistence.criteria.Expression<String> column, String pattern) {
		jakarta.persistence.criteria.Expression<String> folded = criteriaBuilder.function("translate", String.class,
				criteriaBuilder.lower(column), criteriaBuilder.literal(SearchNormalizer.ACCENTED_CHARS),
				criteriaBuilder.literal(SearchNormalizer.PLAIN_CHARS));
		return criteriaBuilder.like(folded, pattern);
	}
}
