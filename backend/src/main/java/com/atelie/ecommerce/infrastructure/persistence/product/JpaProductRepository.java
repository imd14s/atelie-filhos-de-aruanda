package com.atelie.ecommerce.infrastructure.persistence.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@Repository
public interface JpaProductRepository
extends
        JpaRepository<ProductEntity, UUID>,
        JpaSpecificationExecutor<ProductEntity> {

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"variants", "variants.media", "category"})
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ProductEntity p WHERE p.productId = :productId")
    Optional<ProductEntity> findByIdWithLock(@org.springframework.data.repository.query.Param("productId") UUID productId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"variants", "variants.media", "category"})
    Optional<ProductEntity> findByProductId(UUID productId);

    Page<ProductEntity> findAll(Pageable pageable);

    Page<ProductEntity> findByActiveTrue(Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"variants", "variants.media", "category"})
    @Query("SELECT p FROM ProductEntity p WHERE p.active = true AND EXISTS (SELECT 1 FROM ProductVariantEntity v WHERE v.product = p AND v.stockQuantity <= 5 AND v.active = true)")
    List<ProductEntity> findCriticalStock();

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"variants", "variants.media", "category"})
    List<ProductEntity> findByCategory_Id(UUID categoryId);

    Page<ProductEntity> findByCategory_Id(UUID categoryId, Pageable pageable);

    @Query("SELECT p FROM ProductEntity p JOIN p.variants v WHERE LOWER(v.variantName) LIKE LOWER(CONCAT('%', :variantName, '%'))")
    Page<ProductEntity> findByNameContainingIgnoreCase(
            @org.springframework.data.repository.query.Param("variantName") String variantName, Pageable pageable);

    @Query(value = "SELECT p.* FROM products p "
            + "JOIN product_variants pv ON pv.product_id = p.id "
            + "WHERE pv.is_main = true "
            + "AND (to_tsvector('portuguese', pv.name || ' ' || COALESCE(pv.description, '')) @@ plainto_tsquery('portuguese', :query))",
            countQuery = "SELECT count(*) FROM products p "
                    + "JOIN product_variants pv ON pv.product_id = p.id " + "WHERE pv.is_main = true "
                    + "AND (to_tsvector('portuguese', pv.name || ' ' || COALESCE(pv.description, '')) @@ plainto_tsquery('portuguese', :query))",
            nativeQuery = true)
    Page<ProductEntity> fullTextSearch(@org.springframework.data.repository.query.Param("query") String query,
            Pageable pageable);

    long countByActiveTrue();

    // Compatibility aliases
    default Optional<ProductEntity> findById(UUID productId) {
        return findByProductId(productId);
    }

    default List<ProductEntity> findByCategoryId(UUID categoryId) {
        return findByCategory_Id(categoryId);
    }

    default Page<ProductEntity> findByCategoryId(UUID categoryId, Pageable pageable) {
        return findByCategory_Id(categoryId, pageable);
    }
}
