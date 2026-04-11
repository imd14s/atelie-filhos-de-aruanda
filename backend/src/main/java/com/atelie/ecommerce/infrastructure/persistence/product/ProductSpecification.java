package com.atelie.ecommerce.infrastructure.persistence.product;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ProductSpecification {

    public static Specification<ProductEntity> filterProducts(String query, UUID categoryId, String marketplace, String stockFilter) {
        return (root, cq, cb) -> {
            // DISTINCT garantido se o resultado multiplicar as linhas (como joins)
            cq.distinct(true);
            
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("active")));

            Join<ProductEntity, ProductVariantEntity> variantsJoin = root.join("variants", JoinType.INNER);
            
            // Text Search (Name, SKU, Description from the main variant or product)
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
                        
                        jakarta.persistence.criteria.Expression<String> translateVariantDesc = cb.function(
                                "translate",
                                String.class,
                                cb.lower(variantsJoin.get("description")),
                                cb.literal(SearchNormalizer.ACCENTED_CHARS),
                                cb.literal(SearchNormalizer.PLAIN_CHARS)
                        );
                        Predicate variantDescMatch = cb.like(translateVariantDesc, searchPattern);

                        jakarta.persistence.criteria.Expression<String> translateProductDesc = cb.function(
                                "translate",
                                String.class,
                                cb.lower(root.get("description")),
                                cb.literal(SearchNormalizer.ACCENTED_CHARS),
                                cb.literal(SearchNormalizer.PLAIN_CHARS)
                        );
                        Predicate productDescMatch = cb.like(translateProductDesc, searchPattern);
                        
                        Predicate skuMatch = cb.like(cb.lower(variantsJoin.get("sku")), searchPattern);
                        
                        // OR clause for current token in any field
                        tokenPredicates.add(cb.or(variantNameMatch, productNameMatch, variantDescMatch, productDescMatch, skuMatch));
                    }
                    // AND clause combine all tokens (e.g. "vela" AND "7")
                    predicates.add(cb.and(tokenPredicates.toArray(new Predicate[0])));
                }
            }

            // Category Filter
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }

            // Marketplace Filter
            if (marketplace != null && !marketplace.isBlank()) {
                Join<ProductEntity, com.atelie.ecommerce.infrastructure.persistence.service.model.ServiceProviderEntity> marketplacesJoin = root.join("marketplaces", JoinType.INNER);
                predicates.add(cb.equal(marketplacesJoin.get("code"), marketplace));
            }

            // Stock Filter
            if (stockFilter != null && !stockFilter.isBlank()) {
                // By business rules: Main variant defines the product's representative stock
                Predicate isMainVariant = cb.isTrue(variantsJoin.get("isMain"));
                
                if (stockFilter.equalsIgnoreCase("out")) {
                    // Out of stock (<= 0)
                    predicates.add(cb.and(isMainVariant, cb.lessThanOrEqualTo(variantsJoin.get("stockQuantity"), 0)));
                } else if (stockFilter.equalsIgnoreCase("low")) {
                    // Low stock (> 0 && <= 10) // 10 is the generic threshold for low stock alert
                    predicates.add(cb.and(
                            isMainVariant,
                            cb.greaterThan(variantsJoin.get("stockQuantity"), 0),
                            cb.lessThanOrEqualTo(variantsJoin.get("stockQuantity"), 10)
                    ));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
