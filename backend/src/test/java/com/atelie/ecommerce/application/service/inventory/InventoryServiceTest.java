package com.atelie.ecommerce.application.service.inventory;

import com.atelie.ecommerce.domain.inventory.InventoryRepository;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private JpaProductVariantRepository variantRepository;

    @Mock
    private JpaProductRepository productRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private static final String VALID_VARIANT_ID = "550e8400-e29b-41d4-a716-446655440000";

    record AddMovementTestCase(
            String description,
            UUID variantId,
            MovementType type,
            Integer quantity,
            String reason,
            String source,
            boolean variantExists,
            Class<? extends Throwable> expectedException,
            String expectedMessage
    ) {}

    @ParameterizedTest(name = "{0}")
    @MethodSource("addMovementScenarios")
    void addMovement_Ddt(AddMovementTestCase testCase) {
        if (testCase.variantId != null && testCase.variantExists) {
            ProductVariantEntity variant = mock(ProductVariantEntity.class);
            lenient().when(variantRepository.findById(testCase.variantId)).thenReturn(Optional.of(variant));
        } else if (testCase.variantId != null) {
            lenient().when(variantRepository.findById(testCase.variantId)).thenReturn(Optional.empty());
        }

        if (testCase.expectedException != null) {
            Throwable ex = assertThrows(testCase.expectedException, 
                () -> inventoryService.addMovement(testCase.variantId, testCase.type, testCase.quantity, testCase.reason, testCase.source));
            if (testCase.expectedMessage != null) {
                assertTrue(ex.getMessage().contains(testCase.expectedMessage));
            }
        } else {
            inventoryService.addMovement(testCase.variantId, testCase.type, testCase.quantity, testCase.reason, testCase.source);
            verify(inventoryRepository).save(any(InventoryMovementEntity.class));
        }
    }

    static Stream<Arguments> addMovementScenarios() {
        UUID variantId = UUID.fromString(VALID_VARIANT_ID);
        return Stream.of(
                Arguments.of(new AddMovementTestCase("Sucesso com todos os campos", variantId, MovementType.IN, 10, "Reason", "Source", true, null, null)),
                Arguments.of(new AddMovementTestCase("Sucesso com campos nulos", variantId, MovementType.OUT, 5, null, null, true, null, null)),
                Arguments.of(new AddMovementTestCase("Erro: variantId nulo", null, MovementType.IN, 10, null, null, true, IllegalArgumentException.class, "variantId is required")),
                Arguments.of(new AddMovementTestCase("Erro: tipo nulo", variantId, null, 10, null, null, true, IllegalArgumentException.class, "type is required")),
                Arguments.of(new AddMovementTestCase("Erro: quantidade nula", variantId, MovementType.IN, null, null, null, true, IllegalArgumentException.class, "quantity must be >= 0")),
                Arguments.of(new AddMovementTestCase("Erro: quantidade negativa", variantId, MovementType.IN, -1, null, null, true, IllegalArgumentException.class, "quantity must be >= 0")),
                Arguments.of(new AddMovementTestCase("Erro: Variante não encontrada", variantId, MovementType.IN, 10, null, null, false, IllegalArgumentException.class, "Variant not found"))
        );
    }

    @Test
    @DisplayName("getStock - Sucesso")
    void getStock_Success() {
        UUID variantId = UUID.randomUUID();
        when(inventoryRepository.auditCalculatedStockByVariant(variantId)).thenReturn(50);

        int result = inventoryService.getStock(variantId);

        assertEquals(50, result);
        verify(inventoryRepository).auditCalculatedStockByVariant(variantId);
    }

    @Test
    @DisplayName("getStock - Erro variantId nulo")
    void getStock_NullId_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> inventoryService.getStock(null));
    }
}
