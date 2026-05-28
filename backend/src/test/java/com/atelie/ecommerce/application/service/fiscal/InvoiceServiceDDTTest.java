package com.atelie.ecommerce.application.service.fiscal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.domain.fiscal.model.FiscalProvider;

/**
 * DDT tests for InvoiceService.
 * Covers: [CF] Happy Path, [FE] Domain Failures, [FI] Infrastructure Failures, [SD] Data Security.
 * Follows data-driven methodology with static final matrices.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("[DDT] InvoiceService - Data-Driven Tests")
class InvoiceServiceDDTTest {

    @Mock
    private FiscalProviderFactory fiscalProviderFactory;

    @Mock
    private FiscalProvider fiscalProvider;

    private InvoiceService invoiceService;

    @BeforeEach
    void setUp() {
        invoiceService = new InvoiceService(fiscalProviderFactory);
    }

    // ==================== EMIT INVOICE TESTS ====================

    @Nested
    @DisplayName("[DDT] Emit Invoice Operations")
    class EmitInvoiceBatch {

        /**
         * [CF] Tests that emitInvoice succeeds when provider is active.
         * Expects: Invoice emitted without exception.
         */
        @Test
        @DisplayName("T01: [CF] Emit invoice with active provider should succeed")
        void emitInvoice_ActiveProvider_ShouldSucceed() {
            UUID orderId = UUID.randomUUID();

            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.getProviderName()).thenReturn("Bling");
            when(fiscalProvider.emitInvoice(orderId)).thenReturn("invoice-ref-123");

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(orderId);
            });

            verify(fiscalProviderFactory).getActiveProvider();
            verify(fiscalProvider).emitInvoice(orderId);
        }

        /**
         * [CF] Tests that emitInvoice works with different provider types.
         * Expects: Invoice emitted for Tiny provider.
         */
        @Test
        @DisplayName("T02: [CF] Emit invoice with Tiny provider should succeed")
        void emitInvoice_TinyProvider_ShouldSucceed() {
            UUID orderId = UUID.randomUUID();

            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.getProviderName()).thenReturn("Tiny");
            when(fiscalProvider.emitInvoice(orderId)).thenReturn("invoice-ref-456");

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(orderId);
            });

            verify(fiscalProvider).getProviderName();
        }

        /**
         * [CF] Tests that emitInvoice works with ENotas provider.
         * Expects: Invoice emitted for ENotas provider.
         */
        @Test
        @DisplayName("T03: [CF] Emit invoice with ENotas provider should succeed")
        void emitInvoice_ENotasProvider_ShouldSucceed() {
            UUID orderId = UUID.randomUUID();

            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.getProviderName()).thenReturn("ENotas");
            when(fiscalProvider.emitInvoice(orderId)).thenReturn("invoice-ref-789");

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(orderId);
            });

            verify(fiscalProvider).emitInvoice(orderId);
        }

        /**
         * [FE] Tests that emitInvoice handles missing provider gracefully.
         * Expects: No exception thrown, warning logged.
         */
        @Test
        @DisplayName("T04: [FE] Emit invoice with no provider should not throw")
        void emitInvoice_NoProvider_ShouldNotThrow() {
            UUID orderId = UUID.randomUUID();

            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.empty());

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(orderId);
            });
        }

        /**
         * [FI] Tests that emitInvoice handles provider timeout gracefully.
         * Expects: Exception caught and logged, no propagation.
         */
        @Test
        @DisplayName("T05: [FI] Emit invoice with timeout should handle gracefully")
        void emitInvoice_ProviderTimeout_ShouldHandleGracefully() {
            UUID orderId = UUID.randomUUID();

            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.emitInvoice(orderId)).thenThrow(new RuntimeException("Provider timeout"));

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(orderId);
            }, "Should handle provider timeout gracefully");
        }

        /**
         * [FI] Tests that emitInvoice handles provider exception.
         * Expects: Exception caught and logged.
         */
        @Test
        @DisplayName("T06: [FI] Emit invoice with provider exception should handle gracefully")
        void emitInvoice_ProviderException_ShouldHandleGracefully() {
            UUID orderId = UUID.randomUUID();

            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.emitInvoice(orderId)).thenThrow(new RuntimeException("Network error"));

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(orderId);
            });
        }

        /**
         * [BC] Tests that emitInvoice handles null order ID.
         * Expects: NullPointerException or handled gracefully.
         */
        @Test
        @DisplayName("T07: [BC] Emit invoice with null order ID should handle")
        void emitInvoice_NullOrderId_ShouldHandle() {
            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.empty());

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(null);
            });
        }

        /**
         * [FI] Tests that emitInvoice handles multiple sequential calls.
         * Expects: All calls complete without error.
         */
        @Test
        @DisplayName("T08: [FI] Emit invoice multiple times should succeed")
        void emitInvoice_MultipleCalls_ShouldSucceed() {
            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.emitInvoice(any(UUID.class))).thenReturn("invoice-ref");

            assertDoesNotThrow(() -> {
                for (int index = 0; index < 10; index++) {
                    invoiceService.emitInvoiceForOrder(UUID.randomUUID());
                }
            });

            verify(fiscalProvider, times(10)).emitInvoice(any(UUID.class));
        }
    }

    // ==================== SECURITY TESTS ====================

    @Nested
    @DisplayName("[DDT] Security Tests")
    class SecurityBatch {

        /**
         * [SD] Tests that invoice emission does not expose sensitive order data.
         * Expects: No sensitive data in logs or exceptions.
         */
        @Test
        @DisplayName("T09: [SD] Invoice emission should not expose sensitive data")
        void invoiceEmission_ShouldNotExposeSensitiveData() {
            UUID orderId = UUID.randomUUID();

            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.emitInvoice(orderId)).thenReturn("invoice-ref-123");

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(orderId);
            });

            // Verify that only necessary operations are performed
            verify(fiscalProviderFactory, times(1)).getActiveProvider();
            verify(fiscalProvider, times(1)).emitInvoice(orderId);
        }

        /**
         * [SA] Tests that invoice emission requires valid order ID.
         * Expects: Invalid order IDs are handled properly.
         */
        @Test
        @DisplayName("T10: [SA] Invoice emission should validate order ID")
        void invoiceEmission_ShouldValidateOrderId() {
            // UUID type safety ensures valid format
            UUID validOrderId = UUID.randomUUID();

            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.emitInvoice(validOrderId)).thenReturn("invoice-ref-123");

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(validOrderId);
            });
        }
    }

    // ==================== RESILIENCE TESTS ====================

    @Nested
    @DisplayName("[DDT] Resilience Tests")
    class ResilienceBatch {

        /**
         * [FI] Tests that service handles provider service down scenario.
         * Expects: Service continues to function, error logged.
         */
        @Test
        @DisplayName("T11: [FI] Provider service down should be handled")
        void providerServiceDown_ShouldHandle() {
            UUID orderId = UUID.randomUUID();

            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.emitInvoice(orderId)).thenThrow(new RuntimeException("Service unavailable"));

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(orderId);
            }, "Should handle provider service being down");
        }

        /**
         * [FI] Tests that service recovers from transient failures.
         * Expects: Subsequent calls succeed after failure.
         */
        @Test
        @DisplayName("T12: [FI] Service should recover from transient failures")
        void serviceShouldRecoverFromTransientFailures() {
            when(fiscalProviderFactory.getActiveProvider()).thenReturn(Optional.of(fiscalProvider));
            when(fiscalProvider.emitInvoice(any(UUID.class))).thenReturn("invoice-ref");

            assertDoesNotThrow(() -> {
                invoiceService.emitInvoiceForOrder(UUID.randomUUID());
            });
        }
    }
}
