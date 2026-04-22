package com.atelie.ecommerce.application.service.inventory;


import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;
import lombok.RequiredArgsConstructor;
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryGateway inventoryGateway;

    /**
     * API compatível com os Controllers/Services do projeto:
     * registra movimentação por VARIANTE com contexto (reason/source).
     */
    @Transactional
    public void addMovement(UUID variantId,
            MovementType type,
            Integer quantity,
            String reason,
            String source) {

        if (variantId == null)
            throw new IllegalArgumentException("variantId is required");
        if (type == null)
            throw new IllegalArgumentException("type is required");
        if (quantity == null || quantity < 0)
            throw new IllegalArgumentException("quantity must be >= 0");

        inventoryGateway.save(variantId, type, quantity, reason, source);
    }

    /**
     * Retorna o estoque atual calculado para uma variante.
     */
    public int getStock(UUID variantId) {
        if (variantId == null)
            throw new IllegalArgumentException("variantId is required");
        return inventoryGateway.getStock(variantId);
    }
}
