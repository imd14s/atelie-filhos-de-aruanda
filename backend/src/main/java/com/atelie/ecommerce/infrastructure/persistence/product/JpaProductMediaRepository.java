package com.atelie.ecommerce.infrastructure.persistence.product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductMediaEntity;

/**
 * Spring Data JPA repository for {@link ProductMediaEntity}.
 * Provides queries to manage product media cover status per variant.
 */
@Repository
public interface JpaProductMediaRepository extends JpaRepository<ProductMediaEntity, UUID> {

    /**
     * Finds a product media entry by its URL (which corresponds to a media asset's storageKey).
     *
     * @param url the URL/storageKey to search for
     * @return an Optional containing the matching ProductMediaEntity, or empty if not found
     */
    Optional<ProductMediaEntity> findByUrl(String url);

    /**
     * Resets isCover to false for all media entries belonging to the same variant.
     *
     * @param variantId the variant ID whose media covers should be reset
     */
    @Modifying
    @Query("UPDATE ProductMediaEntity pm SET pm.isCover = false WHERE pm.variant.id = :variantId")
    void resetCoverByVariantId(@Param("variantId") UUID variantId);

    /**
     * Finds all media entries belonging to a specific variant.
     *
     * @param variantId the variant ID
     * @return list of ProductMediaEntity for the given variant
     */
    List<ProductMediaEntity> findByVariantId(UUID variantId);
}
