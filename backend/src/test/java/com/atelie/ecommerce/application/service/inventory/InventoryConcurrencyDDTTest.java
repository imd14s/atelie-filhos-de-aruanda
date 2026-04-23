package com.atelie.ecommerce.application.service.inventory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;

@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: Race Condition Tests - Inventory Concurrency")
class InventoryConcurrencyDDTTest {

    @Mock
    private InventoryGateway inventoryGateway;

    @InjectMocks
    private InventoryService inventoryService;

    record RaceConditionScenario(String id, String description, int initialStock, int concurrentRequests,
            int quantityPerRequest, boolean expectFailure, String failureReason) {
    }

    @Test
    @DisplayName("[RC01] Race Condition: Múltiplas requisições simultâneas de decremento com lock")
    void raceCondition_MultipleConcurrentDecrement() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int initialStock = 10;
        int concurrentRequests = 5;
        int quantityPerRequest = 3;

        // Configura o mock para retornar sucesso apenas para as 3 primeiras requisições (10/3 = 3)
        // e falha para as demais
        AtomicInteger callCounter = new AtomicInteger(0);
        when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    int count = callCounter.incrementAndGet();
                    // Apenas 3 decrementos são possíveis (3 x 3 = 9, estoque = 10)
                    if (count <= 3) {
                        InventoryMovementEntity entity = new InventoryMovementEntity();
                        entity.setVariantId(variantId);
                        return Optional.of(entity);
                    }
                    return Optional.empty();
                });

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < concurrentRequests; i++) {
            executor.submit(() -> {
                try {
                    boolean result = inventoryService.decrementStockWithRetry(variantId, quantityPerRequest, "Venda", "concurrent");
                    if (result) {
                        successCount.incrementAndGet();
                    } else {
                        failureCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        System.out.println("Sucesso: " + successCount.get() + ", Falhas: " + failureCount.get());

        // Verifica que não permitiu mais decrementos do que o estoque permite
        assertTrue(successCount.get() <= (initialStock / quantityPerRequest),
                "Não deve permitir mais decrementos do que o estoque disponível");
    }

    @Test
    @DisplayName("[RC02] Race Condition: Múltiplas requisições simultâneas de incremento")
    void raceCondition_MultipleConcurrentIncrement() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int initialStock = 0;
        int concurrentRequests = 10;
        int quantityPerRequest = 1;

        lenient().when(inventoryGateway.getStock(variantId)).thenReturn(initialStock);
        // Incrementos não precisam de lock - salvam diretamente
        lenient().doNothing().when(inventoryGateway).save(any(), eq(MovementType.IN), any(), any(), any());

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < concurrentRequests; i++) {
            executor.submit(() -> {
                try {
                    inventoryService.addMovement(variantId, MovementType.IN, quantityPerRequest, "Reposição",
                            "concurrent");
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    // Erro esperado
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertEquals(concurrentRequests, successCount.get(),
                "Todas as requisições de incremento devem ser bem-sucedidas");
    }

    @Test
    @DisplayName("[RC03] Race Condition: Estoque não deve ficar negativo com validação atômica")
    void raceCondition_StockMustNotGoNegative() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int initialStock = 5;
        int concurrentRequests = 10;
        int quantityPerRequest = 1;

        // Simula decrementos atômicos - apenas 5 com sucesso (estoque inicial)
        AtomicInteger successfulDecrements = new AtomicInteger(0);
        when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    if (successfulDecrements.incrementAndGet() <= initialStock) {
                        InventoryMovementEntity entity = new InventoryMovementEntity();
                        entity.setVariantId(variantId);
                        return Optional.of(entity);
                    }
                    return Optional.empty();
                });

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < concurrentRequests; i++) {
            executor.submit(() -> {
                try {
                    boolean result = inventoryService.decrementStockWithRetry(variantId, quantityPerRequest, "Venda", "concurrent");
                    if (result) {
                        successCount.incrementAndGet();
                    } else {
                        failureCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        System.out.println("Sucesso: " + successCount.get() + ", Falhas: " + failureCount.get());

        // Estoque nunca deve ficar negativo com validação atômica
        assertTrue(successCount.get() <= initialStock,
                "Estoque não deve permitir mais decrementos do que o disponível");
        assertEquals(initialStock, successCount.get(),
                "Deve permitir exatamente o estoque disponível de decrementos");
    }

    @Test
    @DisplayName("[RC04] Boundary: Simultaneous checkout with exact stock")
    void raceCondition_ExactStockCheckout() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int initialStock = 3;
        int concurrentRequests = 3;
        int quantityPerRequest = 1;

        // Simula decrementos atômicos
        AtomicInteger successfulDecrements = new AtomicInteger(0);
        when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    if (successfulDecrements.incrementAndGet() <= initialStock) {
                        InventoryMovementEntity entity = new InventoryMovementEntity();
                        entity.setVariantId(variantId);
                        return Optional.of(entity);
                    }
                    return Optional.empty();
                });

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < concurrentRequests; i++) {
            executor.submit(() -> {
                try {
                    boolean result = inventoryService.decrementStockWithRetry(variantId, quantityPerRequest, "Checkout", "concurrent");
                    if (result) {
                        successCount.incrementAndGet();
                    } else {
                        failureCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        System.out.println("Sucesso: " + successCount.get() + ", Falhas: " + failureCount.get());

        assertEquals(initialStock, successCount.get(),
                "Deve permitir exatamente o estoque disponível");
    }

    @Test
    @DisplayName("[RC05] Retry: Deve tentar novamente em caso de deadlock")
    void raceCondition_ShouldRetryOnDeadlock() {
        UUID variantId = UUID.randomUUID();

        // Primeira chamada falha com CannotAcquireLockException, segunda sucede
        when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
                .thenThrow(new org.springframework.dao.CannotAcquireLockException("Deadlock"))
                .thenReturn(Optional.of(new InventoryMovementEntity()));

        boolean result = inventoryService.decrementStockWithRetry(variantId, 1, "Test", "test", 3);

        assertTrue(result, "Deve conseguir decrementar após retry");
        verify(inventoryGateway, times(2)).decrementStockWithValidation(any(), any(), any(), any());
    }

    @Test
    @DisplayName("[RC06] Exception: Deve lançar exceção após esgotar retries")
    void raceCondition_ShouldThrowAfterMaxRetries() {
        UUID variantId = UUID.randomUUID();

        // Todas as chamadas falham com CannotAcquireLockException
        when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
                .thenThrow(new org.springframework.dao.CannotAcquireLockException("Deadlock"));

        assertThrows(InventoryService.ConcurrentInventoryAccessException.class, () -> {
            inventoryService.decrementStockWithRetry(variantId, 1, "Test", "test", 2);
        });

        verify(inventoryGateway, times(2)).decrementStockWithValidation(any(), any(), any(), any());
    }
}
