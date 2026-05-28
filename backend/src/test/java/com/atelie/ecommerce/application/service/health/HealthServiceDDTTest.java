package com.atelie.ecommerce.application.service.health;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

/**
 * DDT tests for HealthService.
 * Covers: [CF] Happy Path, [FI] Infra Failure.
 * Follows data-driven methodology with static final matrices.
 */
class HealthServiceDDTTest {

    private HealthService service;

    @BeforeEach
    void setUp() {
        service = new HealthService();
    }

    // ==================== STATUS TESTS ====================

    @Nested
    @DisplayName("[DDT] Health Status - getStatus")
    class HealthStatusBatch {

        /**
         * [CF] Tests that getStatus returns "OK" by default.
         * Expects: "OK" string returned.
         */
        @Test
        @DisplayName("T01: [CF] getStatus returns OK")
        void getStatus_Default_ReturnsOk() {
            String status = service.getStatus();

            assertNotNull(status);
            assertEquals("OK", status);
        }

        /**
         * [CF] Tests that getStatus returns non-null value.
         * Expects: status is never null.
         */
        @Test
        @DisplayName("T02: [CF] getStatus never returns null")
        void getStatus_NeverReturnsNull() {
            String status = service.getStatus();

            assertNotNull(status);
        }

        /**
         * [CF] Tests that getStatus returns consistent value.
         * Expects: same value across multiple calls.
         */
        @RepeatedTest(10)
        @DisplayName("T03: [CF] getStatus is consistent")
        void getStatus_IsConsistent_AcrossMultipleCalls() {
            String status = service.getStatus();

            assertEquals("OK", status);
        }

        /**
         * [FI] Tests that HealthService does not throw
         * even under repeated calls (resilience).
         * Expects: no exception thrown.
         */
        @Test
        @DisplayName("T04: [FI] getStatus never throws")
        void getStatus_NeverThrows() {
            assertDoesNotThrow(() -> {
                for (int index = 0; index < 1000; index++) {
                    service.getStatus();
                }
            });
        }

        /**
         * [BC] Tests that getStatus returns exact expected string.
         * Expects: string is exactly "OK", not "ok" or "Ok".
         */
        @Test
        @DisplayName("T05: [BC] getStatus is case-sensitive OK")
        void getStatus_IsCaseSensitive() {
            String status = service.getStatus();

            assertNotEquals("ok", status);
            assertNotEquals("Ok", status);
            assertEquals("OK", status);
        }
    }
}
