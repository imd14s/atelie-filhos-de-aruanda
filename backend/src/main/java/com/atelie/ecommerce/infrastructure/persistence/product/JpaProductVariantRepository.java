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
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface JpaProductVariantRepository
		extends JpaRepository<ProductVariantEntity, UUID>, JpaSpecificationExecutor<ProductVariantEntity> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductVariantEntity v WHERE v.id = ?1")
    Optional<ProductVariantEntity> findByIdWithLock(UUID identifier);

    List<ProductVariantEntity> findByProductId(UUID productId);

    Page<ProductVariantEntity> findByProductId(UUID productId, Pageable pageable);

    boolean existsBySku(String sku);

    @Query("SELECT COUNT(v) > 0 FROM ProductVariantEntity v WHERE v.sku = ?1 AND v.id != ?2")
    boolean existsBySkuAndIdNot(String sku, UUID id);

    Optional<ProductVariantEntity> findBySku(String sku);

    boolean existsBySlug(String slug);

    @Query("SELECT COUNT(v) > 0 FROM ProductVariantEntity v WHERE v.slug = ?1 AND v.id != ?2")
    boolean existsBySlugAndIdNot(String slug, UUID id);

    Optional<ProductVariantEntity> findBySlug(String slug);

    // Decremento Atômico no Nível da VARIANTE
    @Modifying
    @Query("UPDATE ProductVariantEntity v SET v.stock = v.stock - :quantity WHERE v.id = :id AND v.stock >= :quantity")
    int decrementStock(@Param("id") UUID id, @Param("quantity") int quantity);

    // Incremento Atômico
    @Modifying
    @Query("UPDATE ProductVariantEntity v SET v.stock = v.stock + :quantity WHERE v.id = :id")
    void incrementStock(@Param("id") UUID id, @Param("quantity") int quantity);

    @Modifying
    @Query("UPDATE ProductVariantEntity v SET v.isMain = false WHERE v.product.id = :productId")
    void resetMainVariant(@Param("productId") UUID productId);

}
