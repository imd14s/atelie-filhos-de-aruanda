package com.atelie.ecommerce.infrastructure.persistence.product;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.UUID;
import java.util.List;

import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;

@Repository
public interface JpaProductRepository extends JpaRepository<ProductEntity, UUID> {

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ProductEntity p WHERE p.id = :id AND p.deleted = false")
    Optional<ProductEntity> findByIdWithLock(@org.springframework.data.repository.query.Param("id") UUID id);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
        Optional<ProductEntity> findByIdAndDeletedFalse(UUID id);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
        Page<ProductEntity> findByDeletedFalse(Pageable pageable);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
        Page<ProductEntity> findByActiveTrueAndDeletedFalse(Pageable pageable);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
        @Query("SELECT p FROM ProductEntity p WHERE p.active = true AND p.deleted = false AND EXISTS (SELECT 1 FROM ProductVariantEntity v WHERE v.product = p AND v.stockQuantity <= 5 AND v.active = true)")
        List<ProductEntity> findCriticalStock();

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
        java.util.Optional<ProductEntity> findBySlugAndDeletedFalse(String slug);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
        List<ProductEntity> findByCategory_IdAndDeletedFalse(UUID categoryId);

        List<ProductEntity> findByCategory_Id(UUID categoryId);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
        Page<ProductEntity> findByCategory_IdAndDeletedFalse(UUID categoryId, Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
    @Query("SELECT p FROM ProductEntity p JOIN p.variants v WHERE v.isMain = true AND LOWER(v.name) LIKE LOWER(CONCAT('%', :name, '%')) AND p.deleted = false")
    Page<ProductEntity> findByNameContainingIgnoreCaseAndDeletedFalse(@org.springframework.data.repository.query.Param("name") String name, Pageable pageable);

    @Query(value = "SELECT p.* FROM products p " +
                   "JOIN product_variants pv ON pv.product_id = p.id " +
                   "WHERE p.deleted = false AND pv.is_main = true " +
                   "AND (to_tsvector('portuguese', pv.name || ' ' || COALESCE(pv.description, '')) @@ plainto_tsquery('portuguese', :query))", 
           countQuery = "SELECT count(*) FROM products p " +
                        "JOIN product_variants pv ON pv.product_id = p.id " +
                        "WHERE p.deleted = false AND pv.is_main = true " +
                        "AND (to_tsvector('portuguese', pv.name || ' ' || COALESCE(pv.description, '')) @@ plainto_tsquery('portuguese', :query))", 
           nativeQuery = true)
    Page<ProductEntity> fullTextSearch(@org.springframework.data.repository.query.Param("query") String query, Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
    @Query("SELECT p FROM ProductEntity p JOIN p.marketplaces m WHERE m.code = :code AND p.active = true AND p.deleted = false")
    Page<ProductEntity> findByMarketplaces_CodeAndActiveTrueAndDeletedFalse(@org.springframework.data.repository.query.Param("code") String code, Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "variants", "variants.media", "category" })
    @Query("SELECT p FROM ProductEntity p JOIN p.marketplaces m WHERE m.code = :code AND p.category.id = :categoryId AND p.active = true AND p.deleted = false")
    Page<ProductEntity> findByMarketplaces_CodeAndCategory_IdAndActiveTrueAndDeletedFalse(
            @org.springframework.data.repository.query.Param("code") String code, 
            @org.springframework.data.repository.query.Param("categoryId") UUID categoryId, 
            Pageable pageable);

        long countByActiveTrueAndDeletedFalse();

        boolean existsBySlug(String slug);
}
