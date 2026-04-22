package com.atelie.ecommerce.infrastructure.persistence.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface JpaProductVariantRepository extends JpaRepository<ProductVariantEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductVariantEntity v WHERE v.variantId = ?1")
    Optional<ProductVariantEntity> findByIdWithLock(UUID identifier);

    List<ProductVariantEntity> findByProductId(UUID productId);

    Page<ProductVariantEntity> findByProductId(UUID productId, Pageable pageable);

    boolean existsByProductSku(String productSku);

    @Query("SELECT COUNT(v) > 0 FROM ProductVariantEntity v WHERE v.productSku = ?1 AND v.variantId != ?2")
    boolean existsByProductSkuAndVariantIdNot(String productSku, UUID variantId);

    Optional<ProductVariantEntity> findByProductSku(String productSku);

    // Decremento Atômico no Nível da VARIANTE
    @Modifying
    @Query("UPDATE ProductVariantEntity v SET v.stockQuantity = v.stockQuantity - :quantity WHERE v.variantId = :variantId AND v.stockQuantity >= :quantity")
    int decrementStock(@Param("variantId") UUID variantId, @Param("quantity") int quantity);

    // Incremento Atômico
    @Modifying
    @Query("UPDATE ProductVariantEntity v SET v.stockQuantity = v.stockQuantity + :quantity WHERE v.variantId = :variantId")
    void incrementStock(@Param("variantId") UUID variantId, @Param("quantity") int quantity);

    @Modifying
    @Query("UPDATE ProductVariantEntity v SET v.isMain = false WHERE v.product.productId = :productId")
    void resetMainVariant(@Param("productId") UUID productId);

    // Compatibility aliases
    default boolean existsBySku(String stockKeepingUnit) {
        return existsByProductSku(stockKeepingUnit);
    }

    default Optional<ProductVariantEntity> findBySku(String stockKeepingUnit) {
        return findByProductSku(stockKeepingUnit);
    }

    default boolean existsBySkuAndIdNot(String stockKeepingUnit, UUID identifier) {
        return existsByProductSkuAndVariantIdNot(stockKeepingUnit, identifier);
    }

    default List<ProductVariantEntity> findByProductId(UUID productId) {
        return findByProduct_ProductId(productId);
    }

    default Page<ProductVariantEntity> findByProductId(UUID productId, Pageable pageable) {
        return findByProduct_ProductId(productId, pageable);
    }
}
