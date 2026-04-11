package com.atelie.ecommerce.application.service.inventory;

import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceDDTTest {

    @Mock
    private InventoryGateway inventoryGateway;

    @InjectMocks
    private InventoryService inventoryService;

    record InventoryScenario(
        String testId,
        String description,
        UUID variantId,
        MovementType type,
        Integer quantity,
        String reason,
        String source,
        Class<? extends Exception> expectedException,
        String expectedMessage
    ) {}

    static Stream<InventoryScenario> inventoryScenarios() {
        UUID validId = UUID.randomUUID();
        return Stream.of(
            // Caminhos Felizes (CF)
            new InventoryScenario("I01", "[CF] Entrada de estoque válida", validId, MovementType.IN, 10, "Compra", "DDT", null, null),
            new InventoryScenario("I02", "[CF] Baixa de estoque válida", validId, MovementType.OUT, 5, "Venda", "DDT", null, null),
            new InventoryScenario("I03", "[CF] Ajuste manual via entrada", validId, MovementType.IN, 0, "Ajuste", "DDT", null, null),

            // Falhas de Validação (FE)
            new InventoryScenario("I04", "[FE] variantId nulo", null, MovementType.IN, 10, "Erro", "DDT", IllegalArgumentException.class, "variantId is required"),
            new InventoryScenario("I05", "[FE] type nulo", validId, null, 10, "Erro", "DDT", IllegalArgumentException.class, "type is required"),
            new InventoryScenario("I06", "[FE] quantity nula", validId, MovementType.IN, null, "Erro", "DDT", IllegalArgumentException.class, "quantity must be >= 0"),
            new InventoryScenario("I07", "[FE] quantity negativa", validId, MovementType.IN, -5, "Erro", "DDT", IllegalArgumentException.class, "quantity must be >= 0"),
            
            // Boundary Cases (BC)
            new InventoryScenario("I08", "[BC] Razão e fonte nulas (devem ser permitidas pelo service)", validId, MovementType.IN, 1, null, null, null, null)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("inventoryScenarios")
    @DisplayName("DDT - Movimentação de Inventário")
    void addMovement_Scenarios(InventoryScenario scenario) {
        if (scenario.expectedException() != null) {
            Exception exception = assertThrows(scenario.expectedException(), () -> 
                inventoryService.addMovement(scenario.variantId(), scenario.type(), scenario.quantity(), scenario.reason(), scenario.source())
            );
            if (scenario.expectedMessage() != null) {
                assertTrue(exception.getMessage().contains(scenario.expectedMessage()));
            }
        } else {
            inventoryService.addMovement(scenario.variantId(), scenario.type(), scenario.quantity(), scenario.reason(), scenario.source());
            verify(inventoryGateway).save(scenario.variantId(), scenario.type(), scenario.quantity(), scenario.reason(), scenario.source());
        }
    }

    @Test
    @DisplayName("[BC] T09: Consultar estoque por variantId nulo")
    void getStock_NullId() {
        assertThrows(IllegalArgumentException.class, () -> inventoryService.getStock(null));
    }

    @Test
    @DisplayName("[CF] T10: Consultar estoque válido")
    void getStock_Success() {
        UUID id = UUID.randomUUID();
        when(inventoryGateway.getStock(id)).thenReturn(100);
        
        int stock = inventoryService.getStock(id);
        
        assertEquals(100, stock);
        verify(inventoryGateway).getStock(id);
    }
}
