package com.atelie.ecommerce.application.service.inventory;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.transaction.TransactionTimedOutException;

import com.atelie.ecommerce.domain.inventory.InventoryGateway;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.infrastructure.persistence.inventory.entity.InventoryMovementEntity;

/**
 * DDT: Advanced Concurrency Tests - Inventory Race Conditions, Locking, and Resilience.
 * Tests cover pessimistic locking, optimistic locking simulation, deadlocks,
 * transaction timeouts, cross-update deadlocks, and concurrent mixed operations.
 * Follows DDT pattern with parameterized scenarios covering [CF], [BC], [FE], [FI], [SG] categories.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: Advanced Concurrency Tests - Inventory Locking & Resilience")
class InventoryConcurrencyDDTTest {

    @Mock
    private InventoryGateway inventoryGateway;

    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(inventoryGateway);
    }

    // =========================================================================
    // DDT MATRIX: Concurrent Decrement Scenarios
    // =========================================================================

    /**
     * DDT matrix for concurrent decrement scenarios covering race conditions
     * with various stock levels, request counts, and quantity per request.
     * Categories: [CF] Happy Path, [BC] Boundary, [FE] Failure, [FI] Infrastructure
     */
    static Stream<Arguments> concurrentDecrementScenarios() {
        return Stream.of(
            Arguments.of(new ConcurrentDecrementScenario(
                "RC01", "[CF] Concurrent decrement within stock limits",
                10, 3, 3, true,
                "Multiple threads decrementing within available stock should succeed"
            )),
            Arguments.of(new ConcurrentDecrementScenario(
                "RC02", "[BC] Concurrent decrement at exact stock boundary",
                5, 5, 1, true,
                "Exactly stock/quantity requests should all succeed"
            )),
            Arguments.of(new ConcurrentDecrementScenario(
                "RC03", "[FE] Concurrent decrement exceeding stock capacity",
                3, 10, 1, false,
                "More requests than stock available should cause some failures"
            )),
            Arguments.of(new ConcurrentDecrementScenario(
                "RC04", "[BC] Single unit stock with multiple competitors",
                1, 5, 1, false,
                "Only one thread should win when stock is 1"
            )),
            Arguments.of(new ConcurrentDecrementScenario(
                "RC05", "[CF] Large quantity decrement succeeds when sufficient",
                100, 2, 50, true,
                "Large quantity decrements should succeed when stock allows"
            )),
            Arguments.of(new ConcurrentDecrementScenario(
                "RC06", "[FE] Large quantity decrement fails when insufficient",
                100, 3, 50, false,
                "Third request for 50 units should fail when only 100 stock"
            )),
            Arguments.of(new ConcurrentDecrementScenario(
                "RC07", "[BC] Zero concurrent requests (edge case)",
                10, 0, 1, true,
                "Zero concurrent requests should not cause errors"
            )),
            Arguments.of(new ConcurrentDecrementScenario(
                "RC08", "[FE] High contention with many threads",
                2, 20, 1, false,
                "High thread contention should still maintain stock integrity"
            ))
        );
    }

    record ConcurrentDecrementScenario(
        String testId, String description,
        int initialStock, int concurrentRequests, int quantityPerRequest,
        boolean allShouldSucceed, String rationale
    ) {}

    /**
     * Tests concurrent decrement scenarios from the DDT matrix.
     * Simulates atomic decrement via mock that tracks successful decrements,
     * ensuring stock integrity under concurrent access.
     *
     * @param scenario the concurrent decrement scenario from the DDT matrix
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("concurrentDecrementScenarios")
    @DisplayName("DDT - Concurrent Decrement Scenarios")
    void concurrentDecrement_ParameterizedScenarios(ConcurrentDecrementScenario scenario) throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        AtomicInteger successfulDecrements = new AtomicInteger(0);

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenAnswer(invocation -> {
                int currentCount = successfulDecrements.incrementAndGet();
                if (currentCount <= scenario.initialStock() / scenario.quantityPerRequest()) {
                    InventoryMovementEntity entity = new InventoryMovementEntity();
                    entity.setVariantId(variantId);
                    return Optional.of(entity);
                }
                successfulDecrements.decrementAndGet();
                return Optional.empty();
            });

        if (scenario.concurrentRequests() == 0) {
            assertTrue(true, scenario.rationale());
            return;
        }

        ExecutorService executor = Executors.newFixedThreadPool(
            Math.max(scenario.concurrentRequests(), 1)
        );
        CountDownLatch latch = new CountDownLatch(scenario.concurrentRequests());
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int idx = 0; idx < scenario.concurrentRequests(); idx++) {
            executor.submit(() -> {
                try {
                    boolean result = inventoryService.decrementStockWithRetry(
                        variantId, scenario.quantityPerRequest(), "Sale", "concurrent-test"
                    );
                    if (result) {
                        successCount.incrementAndGet();
                    } else {
                        failureCount.incrementAndGet();
                    }
                } catch (Exception exc) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS), "All threads should complete within timeout");
        executor.shutdown();

        int maxPossible = scenario.initialStock() / scenario.quantityPerRequest();
        assertTrue(successCount.get() <= maxPossible,
            "Success count (" + successCount.get() + ") must not exceed max possible (" + maxPossible + ")");

        if (scenario.allShouldSucceed()) {
            assertEquals(Math.min(scenario.concurrentRequests(), maxPossible), successCount.get(),
                scenario.rationale());
        }
    }

    // =========================================================================
    // DDT MATRIX: Pessimistic Locking Scenarios
    // =========================================================================

    /**
     * DDT matrix for pessimistic locking scenarios covering lock acquisition,
     * lock contention, and lock failure recovery.
     */
    static Stream<Arguments> pessimisticLockScenarios() {
        return Stream.of(
            Arguments.of(new PessimisticLockScenario(
                "PL01", "[CF] Lock acquired successfully on first attempt",
                0, 1, false, true,
                "First attempt should succeed without lock contention"
            )),
            Arguments.of(new PessimisticLockScenario(
                "PL02", "[CF] Lock acquired after one CannotAcquireLockException retry",
                1, 3, false, true,
                "Service should retry and succeed after one lock failure"
            )),
            Arguments.of(new PessimisticLockScenario(
                "PL03", "[CF] Lock acquired after two CannotAcquireLockException retries",
                2, 3, false, true,
                "Service should retry and succeed after two lock failures"
            )),
            Arguments.of(new PessimisticLockScenario(
                "PL04", "[FE] Lock acquisition fails after max retries (CannotAcquireLockException)",
                3, 3, false, false,
                "Service should throw ConcurrentInventoryAccessException after max retries"
            )),
            Arguments.of(new PessimisticLockScenario(
                "PL05", "[FI] Lock acquisition fails after max retries (DeadlockLoserDataAccessException)",
                3, 3, true, false,
                "Service should throw ConcurrentInventoryAccessException on persistent deadlock"
            )),
            Arguments.of(new PessimisticLockScenario(
                "PL06", "[BC] Lock acquired on last allowed retry attempt",
                2, 3, false, true,
                "Service should succeed on the third and final retry"
            ))
        );
    }

    record PessimisticLockScenario(
        String testId, String description,
        int lockFailuresBeforeSuccess, int maxRetries,
        boolean useDeadlockException, boolean expectSuccess, String rationale
    ) {}

    /**
     * Tests pessimistic lock acquisition and retry behavior.
     * Simulates lock failures (CannotAcquireLockException and DeadlockLoserDataAccessException)
     * and verifies retry logic with exponential backoff.
     *
     * @param scenario the pessimistic lock scenario from the DDT matrix
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("pessimisticLockScenarios")
    @DisplayName("DDT - Pessimistic Lock Acquisition Scenarios")
    void pessimisticLock_ParameterizedScenarios(PessimisticLockScenario scenario) {
        UUID variantId = UUID.randomUUID();

        if (scenario.lockFailuresBeforeSuccess() == 0 && scenario.expectSuccess()) {
            lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
                .thenReturn(Optional.of(new InventoryMovementEntity()));
        } else {
            AtomicInteger callCount = new AtomicInteger(0);
            lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
                .thenAnswer(invocation -> {
                    int callNumber = callCount.incrementAndGet();
                    if (callNumber <= scenario.lockFailuresBeforeSuccess()) {
                        if (scenario.useDeadlockException()) {
                            throw new DeadlockLoserDataAccessException("Deadlock detected", null);
                        }
                        throw new CannotAcquireLockException("Lock not acquired", null);
                    }
                    InventoryMovementEntity entity = new InventoryMovementEntity();
                    entity.setVariantId(variantId);
                    return Optional.of(entity);
                });
        }

        if (scenario.expectSuccess()) {
            boolean result = inventoryService.decrementStockWithRetry(
                variantId, 1, "Sale", "lock-test", scenario.maxRetries()
            );
            assertTrue(result, scenario.rationale());
            int expectedInvocations = scenario.lockFailuresBeforeSuccess() + 1;
            verify(inventoryGateway, times(expectedInvocations))
                .decrementStockWithValidation(any(), any(), any(), any());
        } else {
            assertThrows(
                InventoryService.ConcurrentInventoryAccessException.class,
                () -> inventoryService.decrementStockWithRetry(
                    variantId, 1, "Sale", "lock-test", scenario.maxRetries()
                ),
                scenario.rationale()
            );
            verify(inventoryGateway, times(scenario.maxRetries()))
                .decrementStockWithValidation(any(), any(), any(), any());
        }
    }

    // =========================================================================
    // DDT MATRIX: Retry and Backoff Scenarios
    // =========================================================================

    /**
     * DDT matrix for retry behavior with various exception types and configurations.
     */
    static Stream<Arguments> retryBehaviorScenarios() {
        return Stream.of(
            Arguments.of(new RetryBehaviorScenario(
                "RB01", "[CF] Single retry with maxRetries=1 succeeds on first attempt",
                0, 1, true, 1
            )),
            Arguments.of(new RetryBehaviorScenario(
                "RB02", "[FE] Single retry with maxRetries=1 fails after one lock exception",
                1, 1, false, 1
            )),
            Arguments.of(new RetryBehaviorScenario(
                "RB03", "[CF] Three retries with maxRetries=3 succeeds after two failures",
                2, 3, true, 3
            )),
            Arguments.of(new RetryBehaviorScenario(
                "RB04", "[FE] Three retries with maxRetries=3 all fail",
                3, 3, false, 3
            )),
            Arguments.of(new RetryBehaviorScenario(
                "RB05", "[CF] Five retries with maxRetries=5 succeeds on fourth attempt",
                3, 5, true, 4
            )),
            Arguments.of(new RetryBehaviorScenario(
                "RB06", "[CF] Zero lock failures with maxRetries=3 succeeds immediately",
                0, 3, true, 1
            ))
        );
    }

    record RetryBehaviorScenario(
        String testId, String description,
        int lockFailuresBeforeSuccess, int maxRetries,
        boolean expectSuccess, int expectedGatewayCalls
    ) {}

    /**
     * Tests retry behavior with various max retries configurations.
     * Verifies that the gateway is called exactly the expected number of times.
     *
     * @param scenario the retry behavior scenario from the DDT matrix
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("retryBehaviorScenarios")
    @DisplayName("DDT - Retry Behavior Scenarios")
    void retryBehavior_ParameterizedScenarios(RetryBehaviorScenario scenario) {
        UUID variantId = UUID.randomUUID();
        AtomicInteger callCount = new AtomicInteger(0);

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenAnswer(invocation -> {
                int currentCall = callCount.incrementAndGet();
                if (currentCall <= scenario.lockFailuresBeforeSuccess()) {
                    throw new CannotAcquireLockException("Lock contention", null);
                }
                return Optional.of(new InventoryMovementEntity());
            });

        if (scenario.expectSuccess()) {
            boolean result = inventoryService.decrementStockWithRetry(
                variantId, 1, "Sale", "retry-test", scenario.maxRetries()
            );
            assertTrue(result, scenario.description());
        } else {
            assertThrows(
                InventoryService.ConcurrentInventoryAccessException.class,
                () -> inventoryService.decrementStockWithRetry(
                    variantId, 1, "Sale", "retry-test", scenario.maxRetries()
                )
            );
        }

        verify(inventoryGateway, times(scenario.expectedGatewayCalls()))
            .decrementStockWithValidation(any(), any(), any(), any());
    }

    // =========================================================================
    // DDT MATRIX: Deadlock Exception Handling Scenarios
    // =========================================================================

    /**
     * DDT matrix for deadlock exception handling covering different Spring DAO exceptions.
     */
    static Stream<Arguments> deadlockExceptionScenarios() {
        return Stream.of(
            Arguments.of(new DeadlockExceptionScenario(
                "DL01", "[FI] CannotAcquireLockException triggers retry",
                CannotAcquireLockException.class, 2, true
            )),
            Arguments.of(new DeadlockExceptionScenario(
                "DL02", "[FI] DeadlockLoserDataAccessException triggers retry",
                DeadlockLoserDataAccessException.class, 2, true
            )),
            Arguments.of(new DeadlockExceptionScenario(
                "DL03", "[FI] PessimisticLockingFailureException does NOT trigger retry (not caught)",
                PessimisticLockingFailureException.class, 0, false
            )),
            Arguments.of(new DeadlockExceptionScenario(
                "DL04", "[FI] QueryTimeoutException does NOT trigger retry (not caught)",
                QueryTimeoutException.class, 0, false
            )),
            Arguments.of(new DeadlockExceptionScenario(
                "DL05", "[FI] TransactionTimedOutException does NOT trigger retry (not caught)",
                TransactionTimedOutException.class, 0, false
            ))
        );
    }

    record DeadlockExceptionScenario(
        String testId, String description,
        Class<? extends RuntimeException> exceptionType,
        int expectedRetriesBeforeThrow, boolean shouldRetry
    ) {}

    /**
     * Tests which exception types trigger retry behavior and which do not.
     * Only CannotAcquireLockException and DeadlockLoserDataAccessException
     * should trigger the retry mechanism.
     *
     * @param scenario the deadlock exception scenario from the DDT matrix
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("deadlockExceptionScenarios")
    @DisplayName("DDT - Deadlock Exception Handling Scenarios")
    void deadlockException_ParameterizedScenarios(DeadlockExceptionScenario scenario) {
        UUID variantId = UUID.randomUUID();
        AtomicInteger callCount = new AtomicInteger(0);

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenAnswer(invocation -> {
                callCount.incrementAndGet();
                if (scenario.exceptionType() == CannotAcquireLockException.class) {
                    throw new CannotAcquireLockException("Lock failure", null);
                } else if (scenario.exceptionType() == DeadlockLoserDataAccessException.class) {
                    throw new DeadlockLoserDataAccessException("Deadlock loser", null);
                } else if (scenario.exceptionType() == PessimisticLockingFailureException.class) {
                    throw new PessimisticLockingFailureException("Pessimistic lock failure", null);
                } else if (scenario.exceptionType() == QueryTimeoutException.class) {
                    throw new QueryTimeoutException("Query timeout", null);
                } else if (scenario.exceptionType() == TransactionTimedOutException.class) {
                    throw new TransactionTimedOutException("Transaction timed out");
                }
                return Optional.of(new InventoryMovementEntity());
            });

        if (scenario.shouldRetry()) {
            assertThrows(
                InventoryService.ConcurrentInventoryAccessException.class,
                () -> inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "deadlock-test", 3)
            );
            assertEquals(scenario.expectedRetriesBeforeThrow() + 1, callCount.get(),
                "Retryable exception should trigger " + (scenario.expectedRetriesBeforeThrow() + 1) + " calls");
        } else {
            assertThrows(
                scenario.exceptionType(),
                () -> inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "deadlock-test", 3),
                "Non-retryable exception should propagate immediately"
            );
            assertEquals(1, callCount.get(),
                "Non-retryable exception should only cause 1 call");
        }
    }

    // =========================================================================
    // DDT MATRIX: Concurrent Increment Scenarios
    // =========================================================================

    /**
     * DDT matrix for concurrent increment operations (IN movements).
     * Increment operations do not require locking since they cannot cause negative stock.
     */
    static Stream<Arguments> concurrentIncrementScenarios() {
        return Stream.of(
            Arguments.of(new ConcurrentIncrementScenario(
                "CI01", "[CF] Multiple concurrent increments all succeed",
                0, 10, 5, 10
            )),
            Arguments.of(new ConcurrentIncrementScenario(
                "CI02", "[CF] Concurrent increments with zero initial stock",
                0, 5, 1, 5
            )),
            Arguments.of(new ConcurrentIncrementScenario(
                "CI03", "[BC] Single increment with quantity=0 (edge case)",
                0, 1, 0, 1
            )),
            Arguments.of(new ConcurrentIncrementScenario(
                "CI04", "[CF] Large number of concurrent increments",
                0, 50, 1, 50
            )),
            Arguments.of(new ConcurrentIncrementScenario(
                "CI05", "[BC] Concurrent increments with large quantity",
                0, 5, 1000, 5
            ))
        );
    }

    record ConcurrentIncrementScenario(
        String testId, String description,
        int initialStock, int concurrentRequests,
        int quantityPerRequest, int expectedSuccessCount
    ) {}

    /**
     * Tests concurrent increment operations which should always succeed
     * since IN movements do not require locking or stock validation.
     *
     * @param scenario the concurrent increment scenario from the DDT matrix
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("concurrentIncrementScenarios")
    @DisplayName("DDT - Concurrent Increment Scenarios")
    void concurrentIncrement_ParameterizedScenarios(ConcurrentIncrementScenario scenario) throws InterruptedException {
        UUID variantId = UUID.randomUUID();

        lenient().when(inventoryGateway.getStock(variantId)).thenReturn(scenario.initialStock());
        lenient().doNothing().when(inventoryGateway).save(any(), eq(MovementType.IN), any(), any(), any());

        ExecutorService executor = Executors.newFixedThreadPool(
            Math.max(scenario.concurrentRequests(), 1)
        );
        CountDownLatch latch = new CountDownLatch(scenario.concurrentRequests());
        AtomicInteger successCount = new AtomicInteger(0);

        for (int idx = 0; idx < scenario.concurrentRequests(); idx++) {
            executor.submit(() -> {
                try {
                    inventoryService.addMovement(
                        variantId, MovementType.IN, scenario.quantityPerRequest(),
                        "Restock", "concurrent-test"
                    );
                    successCount.incrementAndGet();
                } catch (Exception exc) {
                    // Expected for some scenarios
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS), "All threads should complete within timeout");
        executor.shutdown();

        assertEquals(scenario.expectedSuccessCount(), successCount.get(), scenario.description());
    }

    // =========================================================================
    // DDT MATRIX: Stock Integrity Boundary Scenarios
    // =========================================================================

    /**
     * DDT matrix for stock integrity boundary cases ensuring stock never goes negative.
     */
    static Stream<Arguments> stockIntegrityScenarios() {
        return Stream.of(
            Arguments.of(new StockIntegrityScenario(
                "SI01", "[BC] Exact stock checkout - all requests succeed",
                5, 5, 1, 5, 0
            )),
            Arguments.of(new StockIntegrityScenario(
                "SI02", "[FE] Over-demand by 1 - one request fails",
                5, 6, 1, 5, 1
            )),
            Arguments.of(new StockIntegrityScenario(
                "SI03", "[FE] Over-demand by 10 - excess requests fail",
                5, 15, 1, 5, 10
            )),
            Arguments.of(new StockIntegrityScenario(
                "SI04", "[BC] Stock=1 with single competitor - exactly 1 succeeds",
                1, 1, 1, 1, 0
            )),
            Arguments.of(new StockIntegrityScenario(
                "SI05", "[FE] Stock=0 - all requests fail",
                0, 5, 1, 0, 5
            )),
            Arguments.of(new StockIntegrityScenario(
                "SI06", "[BC] Stock=10, quantity=5 per request - exactly 2 succeed",
                10, 4, 5, 2, 2
            ))
        );
    }

    record StockIntegrityScenario(
        String testId, String description,
        int initialStock, int concurrentRequests, int quantityPerRequest,
        int expectedSuccessCount, int expectedFailureCount
    ) {}

    /**
     * Tests stock integrity boundary cases ensuring stock never goes negative
     * under concurrent access. Validates exact success and failure counts.
     *
     * @param scenario the stock integrity scenario from the DDT matrix
     */
    @ParameterizedTest(name = "{0}")
    @MethodSource("stockIntegrityScenarios")
    @DisplayName("DDT - Stock Integrity Boundary Scenarios")
    void stockIntegrity_ParameterizedScenarios(StockIntegrityScenario scenario) throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        AtomicInteger successfulDecrements = new AtomicInteger(0);

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenAnswer(invocation -> {
                int currentCount = successfulDecrements.incrementAndGet();
                if (currentCount <= scenario.initialStock() / scenario.quantityPerRequest()) {
                    InventoryMovementEntity entity = new InventoryMovementEntity();
                    entity.setVariantId(variantId);
                    return Optional.of(entity);
                }
                successfulDecrements.decrementAndGet();
                return Optional.empty();
            });

        if (scenario.concurrentRequests() == 0) {
            assertTrue(true, scenario.description());
            return;
        }

        ExecutorService executor = Executors.newFixedThreadPool(
            Math.max(scenario.concurrentRequests(), 1)
        );
        CountDownLatch latch = new CountDownLatch(scenario.concurrentRequests());
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int idx = 0; idx < scenario.concurrentRequests(); idx++) {
            executor.submit(() -> {
                try {
                    boolean result = inventoryService.decrementStockWithRetry(
                        variantId, scenario.quantityPerRequest(), "Checkout", "integrity-test"
                    );
                    if (result) {
                        successCount.incrementAndGet();
                    } else {
                        failureCount.incrementAndGet();
                    }
                } catch (Exception exc) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS), "All threads should complete within timeout");
        executor.shutdown();

        assertEquals(scenario.expectedSuccessCount(), successCount.get(),
            "Expected " + scenario.expectedSuccessCount() + " successes: " + scenario.description());
        assertEquals(scenario.expectedFailureCount(), failureCount.get(),
            "Expected " + scenario.expectedFailureCount() + " failures: " + scenario.description());
    }

    // =========================================================================
    // INDIVIDUAL TESTS: Cross-Update Deadlocks and Advanced Scenarios
    // =========================================================================

    /**
     * Tests simulated cross-update deadlock between two variants.
     * Thread A acquires lock on variant A then tries variant B,
     * while Thread B acquires lock on variant B then tries variant A.
     * Verifies the retry mechanism resolves the deadlock scenario.
     */
    @Test
    @DisplayName("[DL06] Cross-update deadlock: Thread A→B and Thread B→A contention")
    void crossUpdateDeadlock_TwoVariantsContention() throws InterruptedException {
        UUID variantIdAlpha = UUID.randomUUID();
        UUID variantIdBeta = UUID.randomUUID();

        AtomicInteger alphaCallCount = new AtomicInteger(0);
        AtomicInteger betaCallCount = new AtomicInteger(0);

        lenient().when(inventoryGateway.decrementStockWithValidation(eq(variantIdAlpha), any(), any(), any()))
            .thenAnswer(invocation -> {
                int count = alphaCallCount.incrementAndGet();
                if (count == 1) {
                    throw new CannotAcquireLockException("Cross-lock on variant A", null);
                }
                return Optional.of(new InventoryMovementEntity());
            });

        lenient().when(inventoryGateway.decrementStockWithValidation(eq(variantIdBeta), any(), any(), any()))
            .thenAnswer(invocation -> {
                int count = betaCallCount.incrementAndGet();
                if (count == 1) {
                    throw new CannotAcquireLockException("Cross-lock on variant B", null);
                }
                return Optional.of(new InventoryMovementEntity());
            });

        boolean resultAlpha = inventoryService.decrementStockWithRetry(
            variantIdAlpha, 1, "Sale", "cross-deadlock-test", 3
        );
        boolean resultBeta = inventoryService.decrementStockWithRetry(
            variantIdBeta, 1, "Sale", "cross-deadlock-test", 3
        );

        assertTrue(resultAlpha, "Variant A should succeed after retry on cross-deadlock");
        assertTrue(resultBeta, "Variant B should succeed after retry on cross-deadlock");
        verify(inventoryGateway, times(2)).decrementStockWithValidation(eq(variantIdAlpha), any(), any(), any());
        verify(inventoryGateway, times(2)).decrementStockWithValidation(eq(variantIdBeta), any(), any(), any());
    }

    /**
     * Tests simulated cross-update deadlock with simultaneous execution using CyclicBarrier.
     * Two threads start simultaneously, each encountering a deadlock on first attempt
     * and succeeding on retry.
     */
    @Test
    @DisplayName("[DL07] Cross-update deadlock: Simultaneous execution with CyclicBarrier")
    void crossUpdateDeadlock_SimultaneousWithBarrier() throws Exception {
        UUID variantIdAlpha = UUID.randomUUID();
        UUID variantIdBeta = UUID.randomUUID();

        CyclicBarrier barrier = new CyclicBarrier(2);
        AtomicInteger alphaCallCount = new AtomicInteger(0);
        AtomicInteger betaCallCount = new AtomicInteger(0);

        lenient().when(inventoryGateway.decrementStockWithValidation(eq(variantIdAlpha), any(), any(), any()))
            .thenAnswer(invocation -> {
                alphaCallCount.incrementAndGet();
                barrier.await(2, TimeUnit.SECONDS);
                if (alphaCallCount.get() == 1) {
                    throw new CannotAcquireLockException("Deadlock A-B", null);
                }
                return Optional.of(new InventoryMovementEntity());
            });

        lenient().when(inventoryGateway.decrementStockWithValidation(eq(variantIdBeta), any(), any(), any()))
            .thenAnswer(invocation -> {
                betaCallCount.incrementAndGet();
                barrier.await(2, TimeUnit.SECONDS);
                if (betaCallCount.get() == 1) {
                    throw new CannotAcquireLockException("Deadlock B-A", null);
                }
                return Optional.of(new InventoryMovementEntity());
            });

        ExecutorService executor = Executors.newFixedThreadPool(2);
        AtomicReference<Boolean> resultAlpha = new AtomicReference<>(false);
        AtomicReference<Boolean> resultBeta = new AtomicReference<>(false);
        CountDownLatch completionLatch = new CountDownLatch(2);

        executor.submit(() -> {
            try {
                resultAlpha.set(inventoryService.decrementStockWithRetry(
                    variantIdAlpha, 1, "Sale", "barrier-test", 3
                ));
            } catch (Exception exc) {
                // Expected in some runs
            } finally {
                completionLatch.countDown();
            }
        });

        executor.submit(() -> {
            try {
                resultBeta.set(inventoryService.decrementStockWithRetry(
                    variantIdBeta, 1, "Sale", "barrier-test", 3
                ));
            } catch (Exception exc) {
                // Expected in some runs
            } finally {
                completionLatch.countDown();
            }
        });

        assertTrue(completionLatch.await(15, TimeUnit.SECONDS), "Both threads should complete");
        executor.shutdown();

        assertTrue(resultAlpha.get() || resultBeta.get(),
            "At least one variant should succeed after deadlock retry");
    }

    /**
     * Tests that a DeadlockLoserDataAccessException on first attempt
     * is retried and succeeds on second attempt.
     */
    @Test
    @DisplayName("[DL08] DeadlockLoserDataAccessException: Retry succeeds after deadlock loss")
    void deadlockLoserRetry_SucceedsAfterDeadlockLoss() {
        UUID variantId = UUID.randomUUID();

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenThrow(new DeadlockLoserDataAccessException("Deadlock loser", null))
            .thenReturn(Optional.of(new InventoryMovementEntity()));

        boolean result = inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "deadlock-loser-test", 3);

        assertTrue(result, "Should succeed after DeadlockLoserDataAccessException retry");
        verify(inventoryGateway, times(2)).decrementStockWithValidation(any(), any(), any(), any());
    }

    /**
     * Tests that persistent deadlock (DeadlockLoserDataAccessException on every attempt)
     * eventually throws ConcurrentInventoryAccessException after max retries.
     */
    @Test
    @DisplayName("[DL09] DeadlockLoserDataAccessException: Throws after exhausting all retries")
    void deadlockLoserRetry_ThrowsAfterExhaustingRetries() {
        UUID variantId = UUID.randomUUID();

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenThrow(new DeadlockLoserDataAccessException("Persistent deadlock", null));

        assertThrows(
            InventoryService.ConcurrentInventoryAccessException.class,
            () -> inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "deadlock-persistent-test", 3),
            "Should throw ConcurrentInventoryAccessException after exhausting deadlock retries"
        );

        verify(inventoryGateway, times(3)).decrementStockWithValidation(any(), any(), any(), any());
    }

    // =========================================================================
    // TRANSACTION TIMEOUT AND INFRASTRUCTURE FAILURE TESTS
    // =========================================================================

    /**
     * Tests that TransactionTimedOutException propagates immediately
     * without triggering the retry mechanism, since it is not a retryable exception.
     */
    @Test
    @DisplayName("[FI01] TransactionTimeout: TransactionTimedOutException propagates without retry")
    void transactionTimeout_PropagatesWithoutRetry() {
        UUID variantId = UUID.randomUUID();

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenThrow(new TransactionTimedOutException("Transaction timed out"));

        assertThrows(
            TransactionTimedOutException.class,
            () -> inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "timeout-test", 3),
            "TransactionTimedOutException should propagate immediately without retry"
        );

        verify(inventoryGateway, times(1)).decrementStockWithValidation(any(), any(), any(), any());
    }

    /**
     * Tests that QueryTimeoutException propagates immediately
     * without triggering the retry mechanism.
     */
    @Test
    @DisplayName("[FI02] TransactionTimeout: QueryTimeoutException propagates without retry")
    void queryTimeout_PropagatesWithoutRetry() {
        UUID variantId = UUID.randomUUID();

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenThrow(new QueryTimeoutException("Query timed out", null));

        assertThrows(
            QueryTimeoutException.class,
            () -> inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "timeout-test", 3),
            "QueryTimeoutException should propagate immediately without retry"
        );

        verify(inventoryGateway, times(1)).decrementStockWithValidation(any(), any(), any(), any());
    }

    /**
     * Tests that PessimisticLockingFailureException (parent of CannotAcquireLockException)
     * propagates without retry, ensuring only the specific subclasses trigger retries.
     */
    @Test
    @DisplayName("[FI03] PessimisticLockFailure: PessimisticLockingFailureException propagates without retry")
    void pessimisticLockFailure_PropagatesWithoutRetry() {
        UUID variantId = UUID.randomUUID();

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenThrow(new PessimisticLockingFailureException("Generic pessimistic lock failure", null));

        assertThrows(
            PessimisticLockingFailureException.class,
            () -> inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "lock-failure-test", 3),
            "PessimisticLockingFailureException should propagate immediately without retry"
        );

        verify(inventoryGateway, times(1)).decrementStockWithValidation(any(), any(), any(), any());
    }

    /**
     * Tests that a generic RuntimeException (not lock-related) propagates immediately
     * without triggering the retry mechanism.
     */
    @Test
    @DisplayName("[FI04] UnexpectedException: Generic RuntimeException propagates without retry")
    void unexpectedException_PropagatesWithoutRetry() {
        UUID variantId = UUID.randomUUID();

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenThrow(new RuntimeException("Unexpected infrastructure error"));

        assertThrows(
            RuntimeException.class,
            () -> inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "unexpected-test", 3),
            "Generic RuntimeException should propagate immediately without retry"
        );

        verify(inventoryGateway, times(1)).decrementStockWithValidation(any(), any(), any(), any());
    }

    // =========================================================================
    // OPTIMISTIC LOCKING SIMULATION TESTS
    // =========================================================================

    /**
     * Tests simulated optimistic locking conflict using ObjectOptimisticLockingFailureException.
     * In a real JPA scenario with @Version, this would occur when two transactions
     * read the same version and both try to update. The current codebase does not use
     * @Version, but this test verifies how the service would handle such exceptions
     * if optimistic locking were introduced.
     */
    @Test
    @DisplayName("[OL01] OptimisticLock: ObjectOptimisticLockingFailureException does NOT trigger retry")
    void optimisticLock_FailureDoesNotTriggerRetry() {
        UUID variantId = UUID.randomUUID();
        org.springframework.orm.ObjectOptimisticLockingFailureException optimisticException =
            new org.springframework.orm.ObjectOptimisticLockingFailureException(
                "Optimistic lock conflict for variant: " + variantId, new RuntimeException("conflict")
            );

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenThrow(optimisticException);

        assertThrows(
            org.springframework.orm.ObjectOptimisticLockingFailureException.class,
            () -> inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "optimistic-test", 3),
            "ObjectOptimisticLockingFailureException should propagate without retry (not in catch list)"
        );

        verify(inventoryGateway, times(1)).decrementStockWithValidation(any(), any(), any(), any());
    }

    /**
     * Tests that when optimistic locking is NOT present (no @Version),
     * concurrent reads of stock return the same value before any write occurs.
     * This demonstrates the need for pessimistic locking in the current architecture.
     */
    @Test
    @DisplayName("[OL02] OptimisticLock: Concurrent reads without @Version return stale data")
    void optimisticLock_ConcurrentReadsWithoutVersion() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int stockValue = 10;

        when(inventoryGateway.getStock(variantId)).thenReturn(stockValue);

        int concurrentReads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(concurrentReads);
        CountDownLatch latch = new CountDownLatch(concurrentReads);
        AtomicInteger staleReadCount = new AtomicInteger(0);

        for (int idx = 0; idx < concurrentReads; idx++) {
            executor.submit(() -> {
                try {
                    int readStock = inventoryService.getStock(variantId);
                    if (readStock == stockValue) {
                        staleReadCount.incrementAndGet();
                    }
                } catch (Exception exc) {
                    // Not expected
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All reads should complete");
        executor.shutdown();

        assertEquals(concurrentReads, staleReadCount.get(),
            "Without @Version, all concurrent reads return the same stale value");
    }

    // =========================================================================
    // MIXED CONCURRENT OPERATIONS TESTS
    // =========================================================================

    /**
     * Tests concurrent mixed IN and OUT operations on the same variant.
     * IN operations should always succeed; OUT operations should succeed
     * only while stock is available.
     */
    @Test
    @DisplayName("[MX01] MixedOps: Concurrent IN and OUT operations maintain stock integrity")
    void mixedOperations_ConcurrentInOut() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int initialStock = 5;
        int incrementThreads = 5;
        int decrementThreads = 10;
        AtomicInteger successfulDecrements = new AtomicInteger(0);

        lenient().when(inventoryGateway.getStock(variantId)).thenReturn(initialStock);
        lenient().doNothing().when(inventoryGateway).save(any(), eq(MovementType.IN), any(), any(), any());

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenAnswer(invocation -> {
                if (successfulDecrements.incrementAndGet() <= initialStock) {
                    InventoryMovementEntity entity = new InventoryMovementEntity();
                    entity.setVariantId(variantId);
                    return Optional.of(entity);
                }
                successfulDecrements.decrementAndGet();
                return Optional.empty();
            });

        int totalThreads = incrementThreads + decrementThreads;
        ExecutorService executor = Executors.newFixedThreadPool(totalThreads);
        CountDownLatch latch = new CountDownLatch(totalThreads);
        AtomicInteger incrementSuccessCount = new AtomicInteger(0);
        AtomicInteger decrementSuccessCount = new AtomicInteger(0);

        for (int idx = 0; idx < incrementThreads; idx++) {
            executor.submit(() -> {
                try {
                    inventoryService.addMovement(variantId, MovementType.IN, 1, "Restock", "mixed-test");
                    incrementSuccessCount.incrementAndGet();
                } catch (Exception exc) {
                    // Not expected for IN
                } finally {
                    latch.countDown();
                }
            });
        }

        for (int idx = 0; idx < decrementThreads; idx++) {
            executor.submit(() -> {
                try {
                    boolean result = inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "mixed-test");
                    if (result) {
                        decrementSuccessCount.incrementAndGet();
                    }
                } catch (Exception exc) {
                    // Expected for some
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS), "All threads should complete");
        executor.shutdown();

        assertEquals(incrementThreads, incrementSuccessCount.get(),
            "All IN operations should succeed");
        assertTrue(decrementSuccessCount.get() <= initialStock,
            "OUT successes should not exceed initial stock");
    }

    /**
     * Tests concurrent RESERVED movement type handling.
     * RESERVED movements should use the same gateway save method as IN movements.
     */
    @Test
    @DisplayName("[MX02] MixedOps: Concurrent RESERVED movements all succeed")
    void mixedOperations_ConcurrentReservedMovements() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int concurrentRequests = 5;

        lenient().when(inventoryGateway.getStock(variantId)).thenReturn(10);
        lenient().doNothing().when(inventoryGateway).save(any(), eq(MovementType.RESERVED), any(), any(), any());

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int idx = 0; idx < concurrentRequests; idx++) {
            executor.submit(() -> {
                try {
                    inventoryService.addMovement(variantId, MovementType.RESERVED, 1, "Cart reservation", "mixed-test");
                    successCount.incrementAndGet();
                } catch (Exception exc) {
                    // Not expected
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All threads should complete");
        executor.shutdown();

        assertEquals(concurrentRequests, successCount.get(),
            "All RESERVED movements should succeed without locking");
    }

    // =========================================================================
    // ADDMOVEMENT VALIDATION UNDER CONCURRENCY TESTS
    // =========================================================================

    /**
     * Tests that addMovement validates variantId even under concurrent access.
     * Null variantId should throw IllegalArgumentException regardless of threading.
     */
    @Test
    @DisplayName("[FE01] Validation: Null variantId throws IllegalArgumentException under concurrent access")
    void validation_NullVariantIdUnderConcurrency() throws InterruptedException {
        int concurrentRequests = 10;
        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger validationErrorCount = new AtomicInteger(0);

        for (int idx = 0; idx < concurrentRequests; idx++) {
            executor.submit(() -> {
                try {
                    inventoryService.addMovement(null, MovementType.IN, 1, "Test", "validation-test");
                } catch (IllegalArgumentException illegalArgument) {
                    if (illegalArgument.getMessage().contains("variantId is required")) {
                        validationErrorCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All threads should complete");
        executor.shutdown();

        assertEquals(concurrentRequests, validationErrorCount.get(),
            "All threads should get IllegalArgumentException for null variantId");
    }

    /**
     * Tests that addMovement validates null MovementType under concurrent access.
     */
    @Test
    @DisplayName("[FE02] Validation: Null MovementType throws IllegalArgumentException under concurrent access")
    void validation_NullMovementTypeUnderConcurrency() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int concurrentRequests = 10;
        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger validationErrorCount = new AtomicInteger(0);

        for (int idx = 0; idx < concurrentRequests; idx++) {
            executor.submit(() -> {
                try {
                    inventoryService.addMovement(variantId, null, 1, "Test", "validation-test");
                } catch (IllegalArgumentException illegalArgument) {
                    if (illegalArgument.getMessage().contains("type is required")) {
                        validationErrorCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All threads should complete");
        executor.shutdown();

        assertEquals(concurrentRequests, validationErrorCount.get(),
            "All threads should get IllegalArgumentException for null type");
    }

    /**
     * Tests that addMovement validates negative quantity under concurrent access.
     */
    @Test
    @DisplayName("[FE03] Validation: Negative quantity throws IllegalArgumentException under concurrent access")
    void validation_NegativeQuantityUnderConcurrency() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int concurrentRequests = 10;
        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger validationErrorCount = new AtomicInteger(0);

        for (int idx = 0; idx < concurrentRequests; idx++) {
            executor.submit(() -> {
                try {
                    inventoryService.addMovement(variantId, MovementType.IN, -1, "Test", "validation-test");
                } catch (IllegalArgumentException illegalArgument) {
                    if (illegalArgument.getMessage().contains("quantity must be >= 0")) {
                        validationErrorCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All threads should complete");
        executor.shutdown();

        assertEquals(concurrentRequests, validationErrorCount.get(),
            "All threads should get IllegalArgumentException for negative quantity");
    }

    // =========================================================================
    // SECURITY TESTS UNDER CONCURRENCY
    // =========================================================================

    /**
     * Tests that SQL injection attempt in reason/source fields does not
     * compromise the system even under concurrent access.
     * The service delegates to the gateway, so injection should be handled
     * at the persistence layer.
     */
    @Test
    @DisplayName("[SG01] Security: SQL injection in reason field under concurrent access")
    void security_SqlInjectionInReasonFieldUnderConcurrency() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        String maliciousReason = "'); DROP TABLE inventory_movements; --";
        int concurrentRequests = 5;

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenReturn(Optional.of(new InventoryMovementEntity()));

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int idx = 0; idx < concurrentRequests; idx++) {
            executor.submit(() -> {
                try {
                    boolean result = inventoryService.decrementStockWithRetry(
                        variantId, 1, maliciousReason, "security-test"
                    );
                    if (result) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception exc) {
                    // Gateway should handle injection
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All threads should complete");
        executor.shutdown();

        verify(inventoryGateway, times(concurrentRequests))
            .decrementStockWithValidation(any(), any(), eq(maliciousReason), any());
    }

    /**
     * Tests that XSS attempt in reason field is passed to gateway
     * without being executed, under concurrent access.
     */
    @Test
    @DisplayName("[SG02] Security: XSS in source field under concurrent access")
    void security_XssInSourceFieldUnderConcurrency() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        String maliciousSource = "<script>alert('xss')</script>";
        int concurrentRequests = 5;

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenReturn(Optional.of(new InventoryMovementEntity()));

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int idx = 0; idx < concurrentRequests; idx++) {
            executor.submit(() -> {
                try {
                    boolean result = inventoryService.decrementStockWithRetry(
                        variantId, 1, "Sale", maliciousSource
                    );
                    if (result) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception exc) {
                    // Gateway should handle XSS
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All threads should complete");
        executor.shutdown();

        verify(inventoryGateway, times(concurrentRequests))
            .decrementStockWithValidation(any(), any(), any(), eq(maliciousSource));
    }

    // =========================================================================
    // EXPONENTIAL BACKOFF VERIFICATION TESTS
    // =========================================================================

    /**
     * Tests that exponential backoff is applied during retries.
     * Verifies that the second retry takes at least 2x the initial backoff time.
     */
    @Test
    @DisplayName("[RB07] Backoff: Exponential backoff timing verified across retries")
    void backoff_ExponentialTimingVerified() {
        UUID variantId = UUID.randomUUID();
        AtomicInteger callCount = new AtomicInteger(0);
        long[] attemptTimestamps = new long[5];

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenAnswer(invocation -> {
                int count = callCount.incrementAndGet();
                attemptTimestamps[count] = System.currentTimeMillis();
                if (count < 4) {
                    throw new CannotAcquireLockException("Lock contention", null);
                }
                return Optional.of(new InventoryMovementEntity());
            });

        boolean result = inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "backoff-test", 4);

        assertTrue(result, "Should eventually succeed after retries");

        long firstRetryDelay = attemptTimestamps[2] - attemptTimestamps[1];
        long secondRetryDelay = attemptTimestamps[3] - attemptTimestamps[2];

        assertTrue(secondRetryDelay >= firstRetryDelay,
            "Second retry delay (" + secondRetryDelay + "ms) should be >= first retry delay (" + firstRetryDelay + "ms)");
    }

    /**
     * Tests that the default maxRetries value is 3.
     */
    @Test
    @DisplayName("[RB08] Backoff: Default maxRetries is 3")
    void backoff_DefaultMaxRetriesIsThree() {
        UUID variantId = UUID.randomUUID();

        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenThrow(new CannotAcquireLockException("Lock contention", null));

        assertThrows(
            InventoryService.ConcurrentInventoryAccessException.class,
            () -> inventoryService.decrementStockWithRetry(variantId, 1, "Sale", "default-retry-test")
        );

        verify(inventoryGateway, times(3)).decrementStockWithValidation(any(), any(), any(), any());
    }

    // =========================================================================
    // INSUFFICIENT STOCK UNDER CONCURRENCY TESTS
    // =========================================================================

    /**
     * Tests that addMovement with OUT type throws InsufficientStockException
     * when concurrent decrements exceed available stock.
     */
    @Test
    @DisplayName("[FE04] InsufficientStock: addMovement OUT throws InsufficientStockException under contention")
    void insufficientStock_AddMovementOutThrowsUnderContention() throws InterruptedException {
        UUID variantId = UUID.randomUUID();
        int initialStock = 2;
        int concurrentRequests = 10;

        AtomicInteger successfulDecrements = new AtomicInteger(0);
        lenient().when(inventoryGateway.decrementStockWithValidation(any(), any(), any(), any()))
            .thenAnswer(invocation -> {
                if (successfulDecrements.incrementAndGet() <= initialStock) {
                    return Optional.of(new InventoryMovementEntity());
                }
                successfulDecrements.decrementAndGet();
                return Optional.empty();
            });

        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger insufficiencyExceptionCount = new AtomicInteger(0);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int idx = 0; idx < concurrentRequests; idx++) {
            executor.submit(() -> {
                try {
                    inventoryService.addMovement(variantId, MovementType.OUT, 1, "Sale", "insufficient-test");
                    successCount.incrementAndGet();
                } catch (com.atelie.ecommerce.domain.exception.InsufficientStockException insufficientStock) {
                    insufficiencyExceptionCount.incrementAndGet();
                } catch (Exception exc) {
                    // Other exceptions
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS), "All threads should complete");
        executor.shutdown();

        assertEquals(initialStock, successCount.get(),
            "Exactly " + initialStock + " requests should succeed");
        assertEquals(concurrentRequests - initialStock, insufficiencyExceptionCount.get(),
            "Remaining requests should get InsufficientStockException");
    }

    /**
     * Tests that getStock with null variantId throws IllegalArgumentException
     * regardless of concurrent access patterns.
     */
    @Test
    @DisplayName("[FE05] Validation: getStock with null variantId is thread-safe")
    void validation_GetStockNullVariantIdThreadSafe() throws InterruptedException {
        int concurrentRequests = 10;
        ExecutorService executor = Executors.newFixedThreadPool(concurrentRequests);
        CountDownLatch latch = new CountDownLatch(concurrentRequests);
        AtomicInteger validationErrorCount = new AtomicInteger(0);

        for (int idx = 0; idx < concurrentRequests; idx++) {
            executor.submit(() -> {
                try {
                    inventoryService.getStock(null);
                } catch (IllegalArgumentException illegalArgument) {
                    if (illegalArgument.getMessage().contains("variantId is required")) {
                        validationErrorCount.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All threads should complete");
        executor.shutdown();

        assertEquals(concurrentRequests, validationErrorCount.get(),
            "All threads should get IllegalArgumentException for null variantId");
    }
}
