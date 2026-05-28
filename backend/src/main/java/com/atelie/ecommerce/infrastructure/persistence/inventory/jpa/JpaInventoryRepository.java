package com.atelie.ecommerce.infrastructure.persistence.inventory.jpa;

import java.util.List;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;

@Repository
public interface JpaInventoryRepository extends JpaRepository<InventoryMovementEntity, UUID> {

    @Query("""
        SELECT COALESCE(SUM(
            CASE
                WHEN m.movementType = com.atelie.ecommerce.domain.inventory.MovementType.IN THEN m.quantity
                WHEN m.movementType = com.atelie.ecommerce.domain.inventory.MovementType.OUT THEN -m.quantity
                ELSE 0
            END
        ), 0)
        FROM InventoryMovementEntity m
        WHERE m.variantId = :variantId
        """)
    int auditCalculatedStockByVariant(@Param("variantId") UUID variantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM InventoryMovementEntity m WHERE m.variantId = :variantId ORDER BY m.createdAt DESC")
    List<InventoryMovementEntity> findFirstByVariantIdWithLock(@Param("variantId") UUID variantId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT COALESCE(SUM("
            + "CASE "
            + "WHEN m.movementType = com.atelie.ecommerce.domain.inventory.MovementType.IN THEN m.quantity "
            + "WHEN m.movementType = com.atelie.ecommerce.domain.inventory.MovementType.OUT THEN -m.quantity "
            + "ELSE 0 "
            + "END"
            + "), 0) "
            + "FROM InventoryMovementEntity m "
            + "WHERE m.variantId = :variantId")
    int getCurrentStockWithLock(@Param("variantId") UUID variantId);
}
