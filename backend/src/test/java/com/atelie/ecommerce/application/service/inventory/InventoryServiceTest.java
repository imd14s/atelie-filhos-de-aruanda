package com.atelie.ecommerce.application.service.inventory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;

@ExtendWith(MockitoExtension.class)
@DisplayName("Arquitetura e Domínio: InventoryService (Regras de Estoque)")
class InventoryServiceTest {

	@Mock
	private InventoryGateway inventoryGateway;

	@InjectMocks
	private InventoryService inventoryService;

	private static final String VALID_VARIANT_ID = "550e8400-e29b-41d4-a716-446655440000";

	record AddMovementTestCase(String description, UUID variantId, MovementType type, Integer quantity, String reason,
			String source, Class<? extends Throwable> expectedException, String expectedMessage) {
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("addMovementScenarios")
	void addMovement_Ddt(AddMovementTestCase testCase) {
		if (testCase.variantId != null) {
			lenient().when(inventoryGateway.getStock(testCase.variantId)).thenReturn(100);
			lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
					.thenReturn(java.util.Optional.of(mock(com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity.class))); // Sucesso mockado
		}

		if (testCase.expectedException != null) {
			Throwable ex = assertThrows(testCase.expectedException,
					() -> inventoryService.addMovement(testCase.variantId, testCase.type, testCase.quantity,
							testCase.reason, testCase.source));
			if (testCase.expectedMessage != null) {
				assertTrue(ex.getMessage().contains(testCase.expectedMessage));
			}
		} else {
			inventoryService.addMovement(testCase.variantId, testCase.type, testCase.quantity, testCase.reason,
					testCase.source);
			if (testCase.type == MovementType.IN) {
				verify(inventoryGateway).save(testCase.variantId, testCase.type, testCase.quantity, testCase.reason,
						testCase.source);
			} else {
				verify(inventoryGateway).decrementStockWithValidation(testCase.variantId, testCase.quantity,
						testCase.reason, testCase.source);
			}
		}
	}

	static Stream<Arguments> addMovementScenarios() {
		UUID variantId = UUID.fromString(VALID_VARIANT_ID);
		return Stream.of(
				Arguments.of(new AddMovementTestCase("Sucesso com todos os campos", variantId, MovementType.IN, 10,
						"Reason", "Source", null, null)),
				Arguments.of(new AddMovementTestCase("Sucesso com campos nulos", variantId, MovementType.OUT, 5, null,
						null, null, null)),
				Arguments.of(new AddMovementTestCase("Erro: variantId nulo", null, MovementType.IN, 10, null, null,
						IllegalArgumentException.class, "variantId is required")),
				Arguments.of(new AddMovementTestCase("Erro: tipo nulo", variantId, null, 10, null, null,
						IllegalArgumentException.class, "type is required")),
				Arguments.of(new AddMovementTestCase("Erro: quantidade nula", variantId, MovementType.IN, null, null,
						null, IllegalArgumentException.class, "quantity must be >= 0")),
				Arguments.of(new AddMovementTestCase("Erro: quantidade negativa", variantId, MovementType.IN, -1, null,
						null, IllegalArgumentException.class, "quantity must be >= 0")));
	}

	@Test
	@DisplayName("getStock - Sucesso")
	void getStock_Success() {
		UUID variantId = UUID.randomUUID();
		when(inventoryGateway.getStock(variantId)).thenReturn(50);

		int result = inventoryService.getStock(variantId);

		assertEquals(50, result);
		verify(inventoryGateway).getStock(variantId);
	}

	@Test
	@DisplayName("getStock - Erro variantId nulo")
	void getStock_NullId_ThrowsException() {
		assertThrows(IllegalArgumentException.class, () -> inventoryService.getStock(null));
	}
}
