package com.atelie.ecommerce.infrastructure.persistence.inventory;

import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;
import com.atelie.ecommerce.infrastructure.persistence.inventory.jpa.JpaInventoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class InventoryPersistenceGateway implements InventoryGateway {

    private final JpaInventoryRepository repository;
    private final JpaProductVariantRepository variantRepository;

    @Override
    public void save(UUID variantId, MovementType type, Integer quantity, String reason, String source) {
        var variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new IllegalArgumentException("Variant not found: " + variantId));

        InventoryMovementEntity entity = new InventoryMovementEntity();
        entity.setVariantId(variantId);
        entity.setProduct(variant.getProduct());
        entity.setType(type);
        entity.setQuantity(quantity);
        entity.setReason(reason);
        entity.setReferenceId(source);

        repository.save(entity);
    }

    @Override
    public int getStock(UUID variantId) {
        return repository.auditCalculatedStockByVariant(variantId);
    }

    @Override
    public int auditCalculatedStockByVariant(UUID variantId) {
        return repository.auditCalculatedStockByVariant(variantId);
    }

    @Override
    public int getStockWithLock(UUID variantId) {
        repository.findFirstByVariantIdWithLock(variantId);
        return repository.auditCalculatedStockByVariant(variantId);
    }
}
