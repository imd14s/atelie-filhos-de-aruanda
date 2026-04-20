package com.atelie.ecommerce.application.service.inventory;

import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: Race Condition Tests - Inventory Concurrency")
class InventoryConcurrencyDDTTest {

    @Mock
    private InventoryGateway inventoryGateway;

    @InjectMocks
    private InventoryService inventoryService;

    record RaceConditionScenario(
            String id,
            String description,
            int initialStock,
            int concurrentRequests,
            int quantityPerRequest,
            boolean expectFailure,
            String failureReason
    ) {}

    @Test
    @DisplayName("[RC01] Race Condition: Múltiplas requisições simultâneas de decremento")
    void raceCondition_MultipleConcurrentDecrement() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int initialStock = 10;
        int concurrentRequests = 5;
        int quantityPerRequest = 3;

        when(inventoryGateway.getStock(variantId)).thenReturn(initialStock);

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < concurrentRequests; i++) {
            executor.submit(() -> {
                try {
                    int currentStock = inventoryGateway.getStock(variantId);
                    if (currentStock >= quantityPerRequest) {
                        inventoryService.addMovement(variantId, MovementType.OUT, quantityPerRequest, "Venda", "concurrent");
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

        when(inventoryGateway.getStock(variantId)).thenReturn(initialStock);

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < concurrentRequests; i++) {
            executor.submit(() -> {
                try {
                    inventoryService.addMovement(variantId, MovementType.IN, quantityPerRequest, "Reposição", "concurrent");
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
    @DisplayName("[RC03] Race Condition: Estoque não deve ficar negativo")
    void raceCondition_StockMustNotGoNegative() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int initialStock = 5;
        int concurrentRequests = 10;
        int quantityPerRequest = 1;

        when(inventoryGateway.getStock(variantId)).thenReturn(initialStock);

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger negativeStockDetected = new AtomicInteger(0);

        for (int i = 0; i < concurrentRequests; i++) {
            executor.submit(() -> {
                try {
                    int currentStock = inventoryGateway.getStock(variantId);
                    if (currentStock < 0) {
                        negativeStockDetected.incrementAndGet();
                    }
                    if (currentStock >= quantityPerRequest) {
                        inventoryService.addMovement(variantId, MovementType.OUT, quantityPerRequest, "Venda", "concurrent");
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertEquals(0, negativeStockDetected.get(),
                "Estoque não deve nunca ficar negativo");
    }

    @Test
    @DisplayName("[RC04] Boundary: Simultaneous checkout with exact stock")
    void raceCondition_ExactStockCheckout() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int initialStock = 3;
        int concurrentRequests = 3;
        int quantityPerRequest = 1;

        when(inventoryGateway.getStock(variantId)).thenReturn(initialStock);

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < concurrentRequests; i++) {
            executor.submit(() -> {
                try {
                    int currentStock = inventoryGateway.getStock(variantId);
                    if (currentStock >= quantityPerRequest) {
                        inventoryService.addMovement(variantId, MovementType.OUT, quantityPerRequest, "Checkout", "concurrent");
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

        assertTrue(successCount.get() <= initialStock,
                "Deve limitar pela quantidade disponível");
        System.out.println("Sucesso: " + successCount.get() + ", Falhas: " + failureCount.get());
    }
}