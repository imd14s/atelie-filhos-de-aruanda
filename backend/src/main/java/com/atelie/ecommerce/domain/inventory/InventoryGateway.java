package com.atelie.ecommerce.domain.inventory;

import java.util.Optional;
import java.util.UUID;

import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;

/**
 * Gateway de domínio para operações de inventário. Isola a lógica de negócio do
 * mecanismo de persistência JPA.
 */
public interface InventoryGateway {

    void save(UUID variantId, MovementType type, Integer quantity, String reason, String source);

    int getStock(UUID variantId);

    // Método para auditoria direta no banco se necessário
    int auditCalculatedStockByVariant(UUID variantId);

    // Método com lock pessimista para evitar race condition em decrementos
    int getStockWithLock(UUID variantId);

    /**
     * Decrementa o estoque de uma variante com validação atômica.
     * Usa lock pessimista (FOR UPDATE) para garantir consistência.
     *
     * @param variantId ID da variante
     * @param quantity Quantidade a decrementar
     * @param reason Motivo da movimentação
     * @param source Fonte da movimentação
     * @return Optional contendo a entidade criada se sucesso, ou empty se estoque insuficiente
     */
    Optional<InventoryMovementEntity> decrementStockWithValidation(UUID variantId, Integer quantity, String reason, String source);

    /**
     * Registra uma linha de histórico de movimentação sem alterar o saldo da variante.
     *
     * @param variantId ID da variante
     * @param type Tipo de movimento (IN ou OUT)
     * @param quantity Quantidade movimentada (positiva)
     * @param reason Motivo da movimentação
     * @param source Fonte da movimentação
     */
    void recordMovement(UUID variantId, MovementType type, Integer quantity, String reason, String source);
}
