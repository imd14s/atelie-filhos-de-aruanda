package com.atelie.ecommerce.infrastructure.persistence.inventory;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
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

    /**
     * Registra uma movimentação de inventário e sincroniza o stock da variante.
     * Segundo a spec (inventory-stock.md), todo movimento DEVE atualizar variant.stock.
     *
     * @param variantId ID da variante
     * @param type tipo de movimento (IN ou OUT)
     * @param quantity quantidade movimentada
     * @param reason motivo da movimentação
     * @param source fonte da movimentação
     */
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

        int currentStock = variant.getStock() != null ? variant.getStock() : 0;
        if (type == MovementType.IN) {
            variant.setStock(currentStock + quantity);
        } else if (type == MovementType.OUT) {
            variant.setStock(Math.max(0, currentStock - quantity));
        }
        variantRepository.save(variant);
    }

    /**
     * Retorna o estoque atual de uma variante. Usa variant.stock como fonte
     * primária (fonte de verdade), com fallback para o cálculo de movimentos
     * quando a variante não existe ou stock está nulo.
     *
     * @param variantId ID da variante
     * @return estoque atual da variante
     */
    @Override
    public int getStock(UUID variantId) {
        var variant = variantRepository.findById(variantId);
        if (variant.isPresent() && variant.get().getStock() != null) {
            return variant.get().getStock();
        }
        return repository.auditCalculatedStockByVariant(variantId);
    }

    @Override
    public int auditCalculatedStockByVariant(UUID variantId) {
        return repository.auditCalculatedStockByVariant(variantId);
    }

    @Override
    public int getStockWithLock(UUID variantId) {
        repository.findFirstByVariantIdWithLock(variantId, PageRequest.of(0, 1));
        return repository.auditCalculatedStockByVariant(variantId);
    }

    /**
     * Decrementa o estoque com validação atômica e sincroniza variant.stock.
     * Usa lock pessimista (FOR UPDATE) para garantir consistência.
     *
     * @param variantId ID da variante
     * @param quantity quantidade a decrementar
     * @param reason motivo da movimentação
     * @param source fonte da movimentação
     * @return Optional contendo a entidade criada se sucesso, ou empty se estoque insuficiente
     */
    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public Optional<InventoryMovementEntity> decrementStockWithValidation(UUID variantId, Integer quantity, String reason, String source) {
        int currentStock = repository.getCurrentStockWithLock(variantId);

        if (currentStock < quantity) {
            return Optional.empty();
        }

        var variant = variantRepository.findById(variantId)
            .orElseThrow(() -> new IllegalArgumentException("Variant not found: " + variantId));

        InventoryMovementEntity entity = new InventoryMovementEntity();
        entity.setVariantId(variantId);
        entity.setProduct(variant.getProduct());
        entity.setType(MovementType.OUT);
        entity.setQuantity(quantity);
        entity.setReason(reason);
        entity.setReferenceId(source);

        InventoryMovementEntity saved = repository.save(entity);

        int variantStock = variant.getStock() != null ? variant.getStock() : 0;
        variant.setStock(Math.max(0, variantStock - quantity));
        variantRepository.save(variant);

        return Optional.of(saved);
    }
}
