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
public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT p FROM ProductEntity p WHERE p.id = :id AND p.deleted = false")
        Optional<ProductEntity> findByIdWithLock(@org.springframework.data.repository.query.Param("id") UUID id);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        Optional<ProductEntity> findByIdAndDeletedFalse(UUID id);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        Page<ProductEntity> findByDeletedFalse(Pageable pageable);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        Page<ProductEntity> findByActiveTrueAndDeletedFalse(Pageable pageable);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        @Query("SELECT p FROM ProductEntity p WHERE p.active = true AND p.deleted = false AND EXISTS (SELECT 1 FROM ProductVariantEntity v WHERE v.product = p AND v.stockQuantity <= 5 AND v.active = true)")
        List<ProductEntity> findCriticalStock();

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        java.util.Optional<ProductEntity> findBySlugAndDeletedFalse(String slug);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        List<ProductEntity> findByCategory_IdAndDeletedFalse(UUID categoryId);

        List<ProductEntity> findByCategory_Id(UUID categoryId);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        Page<ProductEntity> findByCategory_IdAndDeletedFalse(UUID categoryId, Pageable pageable);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        Page<ProductEntity> findByNameContainingIgnoreCaseAndDeletedFalse(String name, Pageable pageable);

        @Query(value = "SELECT * FROM products WHERE deleted = false AND to_tsvector('portuguese', name || ' ' || COALESCE(description, '')) @@ plainto_tsquery('portuguese', :query)", countQuery = "SELECT count(*) FROM products WHERE deleted = false AND to_tsvector('portuguese', name || ' ' || COALESCE(description, '')) @@ plainto_tsquery('portuguese', :query)", nativeQuery = true)
        Page<ProductEntity> fullTextSearch(@org.springframework.data.repository.query.Param("query") String query,
                        Pageable pageable);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        @Query("SELECT p FROM ProductEntity p JOIN p.marketplaces m WHERE m.code = :code AND p.active = true AND p.deleted = false")
        Page<ProductEntity> findByMarketplaces_CodeAndActiveTrueAndDeletedFalse(
                        @org.springframework.data.repository.query.Param("code") String code, Pageable pageable);

        @org.springframework.data.jpa.repository.EntityGraph(attributePaths = { "marketplaces", "images", "variants", "variants.images" })
        @Query("SELECT p FROM ProductEntity p JOIN p.marketplaces m WHERE m.code = :code AND p.category.id = :categoryId AND p.active = true AND p.deleted = false")
        Page<ProductEntity> findByMarketplaces_CodeAndCategory_IdAndActiveTrueAndDeletedFalse(
                        @org.springframework.data.repository.query.Param("code") String code,
                        @org.springframework.data.repository.query.Param("categoryId") UUID categoryId,
                        Pageable pageable);

        long countByActiveTrueAndDeletedFalse();

        boolean existsBySlug(String slug);
}
