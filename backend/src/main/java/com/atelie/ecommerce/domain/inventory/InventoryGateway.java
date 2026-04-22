package com.atelie.ecommerce.domain.inventory;


import java.util.UUID;
/**
 * Gateway de domínio para operações de inventário.
 * Isola a lógica de negócio do mecanismo de persistência JPA.
 */
public interface InventoryGateway {

    void save(UUID variantId, MovementType type, Integer quantity, String reason, String source);

    int getStock(UUID variantId);

    // Método para auditoria direta no banco se necessário
    int auditCalculatedStockByVariant(UUID variantId);

    // Método com lock pessimista para evitar race condition em decrementos
    int getStockWithLock(UUID variantId);
}
