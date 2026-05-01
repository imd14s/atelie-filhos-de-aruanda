package com.atelie.ecommerce.application.service.fiscal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegration;
import com.atelie.ecommerce.domain.fiscal.FiscalIntegrationGateway;

/**
 * DDT tests for FiscalIntegrationService.
 * Covers: [CF] Happy Path, [FE] Domain Failures.
 * Follows data-driven methodology with static final matrices.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("[DDT] FiscalIntegrationService - Data-Driven Tests")
class FiscalIntegrationServiceDDTTest {

    @Mock
    private FiscalIntegrationGateway fiscalGateway;

    @Mock
    private UserPrincipal userPrincipal;

    @Captor
    private ArgumentCaptor<FiscalIntegration> integrationCaptor;

    private FiscalIntegrationService fiscalIntegrationService;

    private UUID existingId;
    private Instant now;

    @BeforeEach
    void setUp() {
        existingId = UUID.randomUUID();
        now = Instant.now();
        AuditService auditService = mock(AuditService.class);
        doNothing().when(auditService).log(any(), any(), any(), any(), any());
        fiscalIntegrationService = new FiscalIntegrationService(fiscalGateway, auditService);
    }

    // ==================== FIND ALL TESTS ====================

    @Nested
    @DisplayName("[DDT] Find All Operations")
    class FindAllBatch {

        /**
         * [CF] Tests that findAll returns page of integrations.
         * Expects: Page with correct elements returned.
         */
        @Test
        @DisplayName("T01: [CF] Find all should return page of integrations")
        void findAll_ValidPageable_ShouldReturnPage() {
            Pageable pageable = PageRequest.of(0, 10);
            FiscalIntegration integration1 = new FiscalIntegration(
                UUID.randomUUID(), "Bling", "https://api.bling.com.br", true, now, now);
            FiscalIntegration integration2 = new FiscalIntegration(
                UUID.randomUUID(), "Tiny", "https://api.tiny.com.br", false, now, now);

            Page<FiscalIntegration> expectedPage = new PageImpl<>(
                java.util.List.of(integration1, integration2));
            when(fiscalGateway.findAll(pageable)).thenReturn(expectedPage);

            Page<FiscalIntegration> result = fiscalIntegrationService.findAll(pageable);

            assertNotNull(result);
            assertEquals(2, result.getTotalElements());
            verify(fiscalGateway).findAll(pageable);
        }

        /**
         * [CF] Tests that findAll with empty page returns empty page.
         * Expects: Empty page with zero elements.
         */
        @Test
        @DisplayName("T02: [CF] Find all with no results should return empty page")
        void findAll_NoResults_ShouldReturnEmptyPage() {
            Pageable pageable = PageRequest.of(5, 10);
            Page<FiscalIntegration> emptyPage = new PageImpl<>(java.util.List.of());
            when(fiscalGateway.findAll(pageable)).thenReturn(emptyPage);

            Page<FiscalIntegration> result = fiscalIntegrationService.findAll(pageable);

            assertNotNull(result);
            assertEquals(0, result.getTotalElements());
            assertTrue(result.isEmpty());
        }
    }

    // ==================== SAVE INTEGRATION TESTS ====================

    @Nested
    @DisplayName("[DDT] Save Integration Operations")
    class SaveIntegrationBatch {

        /**
         * [CF] Tests that save creates new integration successfully.
         * Expects: Integration saved with correct provider name.
         */
        @Test
        @DisplayName("T03: [CF] Save valid integration should succeed")
        void save_ValidIntegration_ShouldSucceed() {
            FiscalIntegration newIntegration = new FiscalIntegration(
                null, "Bling", "https://api.bling.com.br", true, now, now);
            FiscalIntegration savedIntegration = new FiscalIntegration(
                existingId, "Bling", "https://api.bling.com.br", true, now, now);

            when(fiscalGateway.save(any(FiscalIntegration.class))).thenReturn(savedIntegration);

            FiscalIntegration result = fiscalIntegrationService.save(newIntegration, userPrincipal);

            assertNotNull(result);
            assertEquals("Bling", result.providerName());
            verify(fiscalGateway).save(any(FiscalIntegration.class));
        }

        /**
         * [CF] Tests that saveIntegration captures all fields correctly.
         * Expects: All fields preserved in saved entity.
         */
        @Test
        @DisplayName("T04: [CF] Save integration should preserve all fields")
        void saveIntegration_PreservesAllFields() {
            FiscalIntegration integration = new FiscalIntegration(
                null, "Tiny", "https://api.tiny.com.br", false, now, now);
            FiscalIntegration savedIntegration = new FiscalIntegration(
                existingId, "Tiny", "https://api.tiny.com.br", false, now, now);

            when(fiscalGateway.save(any(FiscalIntegration.class))).thenReturn(savedIntegration);

            FiscalIntegration result = fiscalIntegrationService.saveIntegration(integration, userPrincipal);

            assertEquals("Tiny", result.providerName());
            assertEquals("https://api.tiny.com.br", result.apiUrl());
            assertFalse(result.active());
        }

        /**
         * [FE] Tests that save with null integration throws exception.
         * Expects: NullPointerException.
         */
        @Test
        @DisplayName("T05: [FE] Save null integration should throw exception")
        void save_NullIntegration_ShouldThrowException() {
            assertThrows(NullPointerException.class, () -> {
                fiscalIntegrationService.save(null, userPrincipal);
            });
        }

        /**
         * [CF] Tests that saveIntegration with valid data succeeds.
         * Expects: Integration saved successfully.
         */
        @Test
        @DisplayName("T06: [CF] Save integration with valid data should succeed")
        void saveIntegration_ValidData_ShouldSucceed() {
            FiscalIntegration integration = new FiscalIntegration(
                null, "ENotas", "https://api.enotas.com.br", true, now, now);
            FiscalIntegration savedIntegration = new FiscalIntegration(
                existingId, "ENotas", "https://api.enotas.com.br", true, now, now);

            when(fiscalGateway.save(any(FiscalIntegration.class))).thenReturn(savedIntegration);

            FiscalIntegration result = fiscalIntegrationService.saveIntegration(integration, userPrincipal);

            assertNotNull(result);
            assertEquals("ENotas", result.providerName());
            verify(fiscalGateway).save(any(FiscalIntegration.class));
        }
    }

    // ==================== EXISTS BY ID TESTS ====================

    @Nested
    @DisplayName("[DDT] Exists By ID Operations")
    class ExistsByIdBatch {

        /**
         * [CF] Tests that existsById returns true for existing ID.
         * Expects: true returned.
         */
        @Test
        @DisplayName("T07: [CF] Exists by ID should return true for existing ID")
        void existsById_ExistingId_ShouldReturnTrue() {
            when(fiscalGateway.existsById(existingId)).thenReturn(true);

            boolean result = fiscalIntegrationService.existsById(existingId);

            assertTrue(result);
            verify(fiscalGateway).existsById(existingId);
        }

        /**
         * [CF] Tests that existsById returns false for non-existing ID.
         * Expects: false returned.
         */
        @Test
        @DisplayName("T08: [CF] Exists by ID should return false for non-existing ID")
        void existsById_NonExistingId_ShouldReturnFalse() {
            when(fiscalGateway.existsById(existingId)).thenReturn(false);

            boolean result = fiscalIntegrationService.existsById(existingId);

            assertFalse(result);
        }
    }

    // ==================== DELETE BY ID TESTS ====================

    @Nested
    @DisplayName("[DDT] Delete By ID Operations")
    class DeleteByIdBatch {

        /**
         * [CF] Tests that deleteById removes integration successfully.
         * Expects: Integration deleted without exception.
         */
        @Test
        @DisplayName("T09: [CF] Delete by ID should succeed")
        void deleteById_ExistingId_ShouldSucceed() {
            doNothing().when(fiscalGateway).deleteById(existingId);

            assertDoesNotThrow(() -> {
                fiscalIntegrationService.deleteById(existingId, userPrincipal);
            });

            verify(fiscalGateway).deleteById(existingId);
        }

        /**
         * [CF] Tests that deleteById calls gateway correctly.
         * Expects: Gateway method called with correct ID.
         */
        @Test
        @DisplayName("T10: [CF] Delete by ID should call gateway")
        void deleteById_ShouldCallGateway() {
            doNothing().when(fiscalGateway).deleteById(existingId);

            fiscalIntegrationService.deleteById(existingId, userPrincipal);

            verify(fiscalGateway).deleteById(existingId);
        }
    }
}
