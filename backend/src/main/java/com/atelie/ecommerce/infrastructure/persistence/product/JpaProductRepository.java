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
    @Query("SELECT p FROM ProductEntity p WHERE p.id = :productId")
    Optional<ProductEntity> findByIdWithLock(@org.springframework.data.repository.query.Param("productId") UUID productId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"variants", "variants.media", "category"})
    Optional<ProductEntity> findById(UUID productId);

    Page<ProductEntity> findAll(Pageable pageable);

    Page<ProductEntity> findByActiveTrue(Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"variants", "variants.media", "category"})
    @Query("SELECT DISTINCT p FROM ProductEntity p JOIN p.variants v WHERE p.active = true AND v.stock <= 5 AND v.active = true")
    List<ProductEntity> findCriticalStock();

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"variants", "variants.media", "category"})
    @Query("SELECT p FROM ProductEntity p WHERE p.category.id = :categoryId")
    List<ProductEntity> findByCategoryId(@org.springframework.data.repository.query.Param("categoryId") UUID categoryId);

    @Query("SELECT p FROM ProductEntity p WHERE p.category.id = :categoryId")
    Page<ProductEntity> findByCategoryId(@org.springframework.data.repository.query.Param("categoryId") UUID categoryId, Pageable pageable);

    Page<ProductEntity> findByActiveTrueAndCategoryId(UUID categoryId, Pageable pageable);

@Query("SELECT p FROM ProductEntity p JOIN p.variants v WHERE LOWER(v.title) LIKE LOWER(CONCAT('%', :variantName, '%'))")
Page<ProductEntity> findByNameContainingIgnoreCase(
@org.springframework.data.repository.query.Param("variantName") String variantName, Pageable pageable);

@Query(value = "SELECT DISTINCT p.*, "
+ "(SELECT COALESCE(SUM(v.stock), 0) FROM product_variants v WHERE v.product_id = p.id AND v.active = true) AS stock "
+ "FROM products p "
+ "JOIN product_variants pv ON pv.product_id = p.id "
+ "WHERE to_tsvector('portuguese', pv.title || ' ' || COALESCE(pv.color, '') || ' ' || COALESCE(pv.size, '')) @@ plainto_tsquery('portuguese', :query)",
countQuery = "SELECT COUNT(DISTINCT p.id) FROM products p "
+ "JOIN product_variants pv ON pv.product_id = p.id "
+ "WHERE to_tsvector('portuguese', pv.title || ' ' || COALESCE(pv.color, '') || ' ' || COALESCE(pv.size, '')) @@ plainto_tsquery('portuguese', :query)",
nativeQuery = true)
Page<ProductEntity> fullTextSearch(@org.springframework.data.repository.query.Param("query") String query,
Pageable pageable);

    long countByActiveTrue();

}
