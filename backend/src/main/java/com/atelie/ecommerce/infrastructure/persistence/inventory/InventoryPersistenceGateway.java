package com.atelie.ecommerce.infrastructure.persistence.inventory;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;
import com.atelie.ecommerce.infrastructure.persistence.inventory.jpa.JpaInventoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;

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

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public Optional<InventoryMovementEntity> decrementStockWithValidation(UUID variantId, Integer quantity, String reason, String source) {
        // Obtém estoque atual com lock pessimista
        int currentStock = repository.getCurrentStockWithLock(variantId);

        // Valida se há estoque suficiente
        if (currentStock < quantity) {
            return Optional.empty();
        }

        // Busca a variante
        var variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new IllegalArgumentException("Variant not found: " + variantId));

        // Cria movimento de saída
        InventoryMovementEntity entity = new InventoryMovementEntity();
        entity.setVariantId(variantId);
        entity.setProduct(variant.getProduct());
        entity.setType(MovementType.OUT);
        entity.setQuantity(quantity);
        entity.setReason(reason);
        entity.setReferenceId(source);

        InventoryMovementEntity saved = repository.save(entity);
        return Optional.of(saved);
    }
}
