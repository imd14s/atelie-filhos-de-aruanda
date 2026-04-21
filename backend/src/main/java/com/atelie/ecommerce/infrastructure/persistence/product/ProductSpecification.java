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
        return (root, cq, cb) -> {
            cq.distinct(true);
            
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("active")));

            Join<ProductEntity, ProductVariantEntity> variantsJoin = root.join("variants", JoinType.INNER);
            
            if (query != null && !query.isBlank()) {
                List<String> tokens = SearchNormalizer.tokenize(query);
                if (!tokens.isEmpty()) {
                    List<Predicate> tokenPredicates = new ArrayList<>();
                    for (String token : tokens) {
                        String escapedToken = SearchNormalizer.escapeLikePattern(token);
                        String searchPattern = "%" + escapedToken + "%";

                        jakarta.persistence.criteria.Expression<String> translateVariantName = cb.function(
                                "translate",
                                String.class,
                                cb.lower(variantsJoin.get("name")),
                                cb.literal(SearchNormalizer.ACCENTED_CHARS),
                                cb.literal(SearchNormalizer.PLAIN_CHARS)
                        );
                        Predicate variantNameMatch = cb.like(translateVariantName, searchPattern);
                        
                        jakarta.persistence.criteria.Expression<String> translateProductName = cb.function(
                                "translate",
                                String.class,
                                cb.lower(root.get("name")),
                                cb.literal(SearchNormalizer.ACCENTED_CHARS),
                                cb.literal(SearchNormalizer.PLAIN_CHARS)
                        );
                        Predicate productNameMatch = cb.like(translateProductName, searchPattern);
                        
                        Predicate or = cb.or(variantNameMatch, productNameMatch);
                        tokenPredicates.add(or);
                    }
                    predicates.add(cb.and(tokenPredicates.toArray(new Predicate[0])));
                }
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }

            if (stockFilter != null && !stockFilter.isBlank()) {
                Predicate isMainVariant = cb.isTrue(variantsJoin.get("isMain"));
                
                if (stockFilter.equalsIgnoreCase("out")) {
                    predicates.add(cb.and(isMainVariant, cb.lessThanOrEqualTo(variantsJoin.get("stock"), 0)));
                } else if (stockFilter.equalsIgnoreCase("low")) {
                    predicates.add(cb.and(
                            isMainVariant,
                            cb.greaterThan(variantsJoin.get("stock"), 0),
                            cb.lessThanOrEqualTo(variantsJoin.get("stock"), 10)
                    ));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}