package com.atelie.ecommerce.infrastructure.persistence.inventory.jpa;

import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaInventoryRepository extends JpaRepository<InventoryMovementEntity, UUID> {

    @Query("""
        SELECT COALESCE(SUM(
        CASE
            WHEN m.type = 'IN' THEN m.quantity
            WHEN m.type = 'OUT' THEN -m.quantity
            ELSE 0
        END
        ), 0)
        FROM InventoryMovementEntity m
        WHERE m.variantId = :variantId
        """)
    int auditCalculatedStockByVariant(@Param("variantId") UUID variantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM InventoryMovementEntity m WHERE m.variantId = :variantId ORDER BY m.createdAt DESC LIMIT 1")
    Optional<InventoryMovementEntity> findFirstByVariantIdWithLock(@Param("variantId") UUID variantId);
}
