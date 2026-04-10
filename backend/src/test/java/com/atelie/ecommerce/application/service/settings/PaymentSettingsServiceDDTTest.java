package com.atelie.ecommerce.application.service.settings;

import com.atelie.ecommerce.domain.payment.PaymentProviderGateway;
import com.atelie.ecommerce.domain.payment.model.PaymentProvider;
import com.atelie.ecommerce.domain.payment.model.PaymentConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * DDT: PaymentSettingsServiceDDTTest
 * Matriz de dados para validar serviço de configurações de pagamento.
 * Segue metodologia DDT com análise de fronteiras, segurança e invariantes de negócio.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: PaymentSettingsService - Matriz de Configurações")
class PaymentSettingsServiceDDTTest {

    @Mock
    private PaymentProviderGateway paymentGateway;

    @InjectMocks
    private PaymentSettingsService paymentSettingsService;

    /**
     * Matriz de dados DDT para casos de sucesso de CRUD.
     * Cada entrada contém: provider, operation, expectedResult, description
     */
    static Stream<Arguments> successfulCrudCases() {
        UUID providerId = UUID.randomUUID();
        PaymentProvider sampleProvider = createPaymentProvider(providerId, "Mercado Pago", true);
        PaymentProvider disabledProvider = createPaymentProvider(providerId, "Mercado Pago", false);
        PaymentProvider updatedProvider = createPaymentProvider(providerId, "Mercado Pago Updated", true);
        
        return Stream.of(
            // findAll - Lista vazia
            Arguments.of(
                List.of(),
                "findAll",
                List.of(),
                "empty provider list"
            ),
            // findAll - Lista com múltiplos provedores
            Arguments.of(
                List.of(
                    createPaymentProvider(UUID.randomUUID(), "Mercado Pago", true),
                    createPaymentProvider(UUID.randomUUID(), "Stripe", false),
                    createPaymentProvider(UUID.randomUUID(), "Pagar.me", true)
                ),
                "findAll",
                3,
                "multiple providers list"
            ),
            // findById - Provedor encontrado
            Arguments.of(
                sampleProvider,
                "findById",
                Optional.of(sampleProvider),
                "provider found by ID"
            ),
            // findById - Provedor não encontrado
            Arguments.of(
                null,
                "findById",
                Optional.empty(),
                "provider not found"
            ),
            // save - Novo provedor
            Arguments.of(
                sampleProvider,
                "save",
                sampleProvider,
                "save new provider"
            ),
            // update - Provedor existente
            Arguments.of(
                updatedProvider,
                "update",
                Optional.of(updatedProvider),
                "update existing provider"
            ),
            // toggle - Habilitar provedor
            Arguments.of(
                disabledProvider,
                "toggle_enable",
                Optional.of(createPaymentProvider(providerId, "Mercado Pago", true)),
                "enable provider"
            ),
            // toggle - Desabilitar provedor
            Arguments.of(
                sampleProvider,
                "toggle_disable",
                Optional.of(createPaymentProvider(providerId, "Mercado Pago", false)),
                "disable provider"
            )
        );
    }

    /**
     * Matriz de dados DDT para casos de segurança e mascaramento.
     * Cada entrada contém: config, expectedMaskedPattern, description, securityLevel
     */
    static Stream<Arguments> securityMaskingCases() {
        return Stream.of(
            // Token curto (<= 4 caracteres)
            Arguments.of(
                new PaymentConfig("pk_test_123", "1234", "secret123", false),
                "****",
                "short access token masking",
                "HIGH"
            ),
            // Token longo
            Arguments.of(
                new PaymentConfig("pk_test_123", "sk_test_abcdefghijklmnop1234567890", "hook_secret_abcdef", true),
                "****...7890",
                "long access token masking",
                "HIGH"
            ),
            // Token null
            Arguments.of(
                new PaymentConfig("pk_test_123", null, null, false),
                null,
                "null token and secret",
                "MEDIUM"
            ),
            // Token vazio
            Arguments.of(
                new PaymentConfig("pk_test_123", "", "", true),
                "****",
                "empty token and secret",
                "MEDIUM"
            ),
            // Token com caracteres especiais
            Arguments.of(
                new PaymentConfig("pk_test_123", "sk_test_!@#$%^&*()", "hook_!@#$%^&*()", false),
                "****...&*()",
                "special characters in token",
                "HIGH"
            )
        );
    }

    /**
     * Matriz de dados DDT para casos de erro e validação.
     * Cada entrada contém: provider, operation, expectedException, description, securityLevel
     */
    static Stream<Arguments> errorAndValidationCases() {
        UUID providerId = UUID.randomUUID();
        PaymentProvider invalidProvider = createPaymentProvider(providerId, "", true); // Nome vazio
        
        return Stream.of(
            // update - ID não encontrado
            Arguments.of(
                createPaymentProvider(providerId, "Mercado Pago", true),
                "update_not_found",
                Optional.empty(),
                "update non-existent provider",
                "MEDIUM"
            ),
            // toggle - ID não encontrado
            Arguments.of(
                null,
                "toggle_not_found",
                Optional.empty(),
                "toggle non-existent provider",
                "MEDIUM"
            ),
            // Provider com dados inválidos (deve ser rejeitado pelo gateway)
            Arguments.of(
                invalidProvider,
                "save_invalid",
                null, // O gateway deve lidar com a validação
                "provider with empty name",
                "LOW"
            ),
            // Provider com configuração null
            Arguments.of(
                createPaymentProviderWithNullConfig(providerId),
                "save_null_config",
                null,
                "provider with null config",
                "MEDIUM"
            )
        );
    }

    @ParameterizedTest(name = "[{index}] {3}")
    @MethodSource("successfulCrudCases")
    @DisplayName("DDT: Successful CRUD Operations")
    void paymentSettingsService_SuccessfulCrudCases(
            Object input,
            String operation,
            Object expectedResult,
            String description) {
        
        // Arrange
        UUID providerId = UUID.randomUUID();
        
        switch (operation) {
            case "findAll":
                when(paymentGateway.findAll()).thenReturn((List<PaymentProvider>) input);
                List<PaymentProvider> result = paymentSettingsService.findAll();
                assertEquals(expectedResult, result);
                break;
                
            case "findById":
                if (input != null) {
                    PaymentProvider provider = (PaymentProvider) input;
                    when(paymentGateway.findById(providerId)).thenReturn(Optional.of(provider));
                    Optional<PaymentProvider> found = paymentSettingsService.findById(providerId);
                    assertEquals(expectedResult, found);
                } else {
                    when(paymentGateway.findById(providerId)).thenReturn(Optional.empty());
                    Optional<PaymentProvider> found = paymentSettingsService.findById(providerId);
                    assertEquals(expectedResult, found);
                }
                break;
                
            case "save":
                PaymentProvider saveProvider = (PaymentProvider) input;
                when(paymentGateway.save(saveProvider)).thenReturn(saveProvider);
                PaymentProvider saved = paymentSettingsService.save(saveProvider);
                assertEquals(expectedResult, saved);
                break;
                
            case "update":
                PaymentProvider updateProvider = (PaymentProvider) input;
                when(paymentGateway.findById(providerId)).thenReturn(Optional.of(updateProvider));
                when(paymentGateway.save(any(PaymentProvider.class))).thenReturn(updateProvider);
                Optional<PaymentProvider> updated = paymentSettingsService.update(providerId, updateProvider);
                assertEquals(expectedResult, updated);
                break;
                
            case "toggle_enable":
                PaymentProvider disableProvider = (PaymentProvider) input;
                when(paymentGateway.findById(providerId)).thenReturn(Optional.of(disableProvider));
                when(paymentGateway.save(any(PaymentProvider.class))).thenAnswer(invocation -> {
                    PaymentProvider p = invocation.getArgument(0);
                    return createPaymentProvider(p.getId(), p.getName(), true);
                });
                Optional<PaymentProvider> enabled = paymentSettingsService.toggle(providerId, true);
                assertTrue(enabled.isPresent());
                assertTrue(enabled.get().getEnabled());
                break;
                
            case "toggle_disable":
                PaymentProvider enableProvider = (PaymentProvider) input;
                when(paymentGateway.findById(providerId)).thenReturn(Optional.of(enableProvider));
                when(paymentGateway.save(any(PaymentProvider.class))).thenAnswer(invocation -> {
                    PaymentProvider p = invocation.getArgument(0);
                    return createPaymentProvider(p.getId(), p.getName(), false);
                });
                Optional<PaymentProvider> disabled = paymentSettingsService.toggle(providerId, false);
                assertTrue(disabled.isPresent());
                assertFalse(disabled.get().getEnabled());
                break;
        }
    }

    @ParameterizedTest(name = "[{index}] {2} (Security: {4})")
    @MethodSource("securityMaskingCases")
    @DisplayName("DDT: Security Masking Validation")
    void maskConfig_SecurityMaskingValidation(
            PaymentConfig config,
            String expectedMaskedPattern,
            String description,
            String securityLevel) {
        
        // Act
        PaymentConfig masked = paymentSettingsService.maskConfig(config);
        
        // Assert
        if (config == null) {
            assertNull(masked);
            return;
        }
        
        // Public key não deve ser mascarado
        assertEquals(config.publicKey(), masked.publicKey());
        
        // Verificar mascaramento do access token
        if (config.accessToken() == null || config.accessToken().isEmpty()) {
            assertEquals("****", masked.accessToken());
        } else if (expectedMaskedPattern != null) {
            if (config.accessToken().length() <= 4) {
                assertEquals("****", masked.accessToken());
            } else {
                assertTrue(masked.accessToken().startsWith("****..."));
                assertTrue(masked.accessToken().endsWith(config.accessToken().substring(config.accessToken().length() - 4)));
            }
        }
        
        // Verificar mascaramento do webhook secret
        if (config.webhookSecret() == null || config.webhookSecret().isEmpty()) {
            assertEquals("****", masked.webhookSecret());
        } else {
            assertTrue(masked.webhookSecret().startsWith("****..."));
        }
        
        // Sandbox flag não deve ser alterada
        assertEquals(config.sandbox(), masked.sandbox());
    }

    @ParameterizedTest(name = "[{index}] {3} (Security: {4})")
    @MethodSource("errorAndValidationCases")
    @DisplayName("DDT: Error and Validation Cases")
    void paymentSettingsService_ErrorAndValidationCases(
            Object input,
            String operation,
            Object expectedResult,
            String description,
            String securityLevel) {
        
        // Arrange
        UUID providerId = UUID.randomUUID();
        
        switch (operation) {
            case "update_not_found":
                PaymentProvider provider = (PaymentProvider) input;
                when(paymentGateway.findById(providerId)).thenReturn(Optional.empty());
                Optional<PaymentProvider> updated = paymentSettingsService.update(providerId, provider);
                assertEquals(expectedResult, updated);
                break;
                
            case "toggle_not_found":
                when(paymentGateway.findById(providerId)).thenReturn(Optional.empty());
                Optional<PaymentProvider> toggled = paymentSettingsService.toggle(providerId, true);
                assertEquals(expectedResult, toggled);
                break;
                
            case "save_invalid":
                // O gateway deve lidar com validação
                PaymentProvider invalidProvider = (PaymentProvider) input;
                when(paymentGateway.save(invalidProvider)).thenReturn(invalidProvider);
                PaymentProvider saved = paymentSettingsService.save(invalidProvider);
                assertNotNull(saved);
                break;
                
            case "save_null_config":
                PaymentProvider nullConfigProvider = (PaymentProvider) input;
                when(paymentGateway.save(nullConfigProvider)).thenReturn(nullConfigProvider);
                PaymentProvider savedNull = paymentSettingsService.save(nullConfigProvider);
                assertNotNull(savedNull);
                break;
        }
    }

    /**
     * Teste de invariante de segurança: Verificar que dados sensíveis nunca são expostos.
     */
    @ParameterizedTest
    @MethodSource("securityInvariantCases")
    @DisplayName("DDT: Security Invariant - Sensitive Data Never Exposed")
    void securityInvariant_SensitiveDataNeverExposed(PaymentConfig config) {
        // Act
        PaymentConfig masked = paymentSettingsService.maskConfig(config);
        
        // Assert - Verificar que tokens nunca são expostos em claro
        if (config != null && config.accessToken() != null && config.accessToken().length() > 0) {
            assertNotEquals(config.accessToken(), masked.accessToken());
            assertTrue(masked.accessToken().contains("****"));
        }
        
        if (config != null && config.webhookSecret() != null && config.webhookSecret().length() > 0) {
            assertNotEquals(config.webhookSecret(), masked.webhookSecret());
            assertTrue(masked.webhookSecret().contains("****"));
        }
    }

    static Stream<Arguments> securityInvariantCases() {
        return Stream.of(
            Arguments.of(new PaymentConfig("pk_test_123", "sk_test_abcdef123456", "hook_secret_789", true)),
            Arguments.of(new PaymentConfig("pk_live_xyz", "sk_live_verylongtokenhere", "verylonghooksecret", false)),
            Arguments.of(new PaymentConfig("pk_test_short", "1234", "5678", true))
        );
    }

    /**
     * Teste de invariante de idempotência: Operações repetidas devem ter o mesmo efeito.
     */
    @ParameterizedTest
    @MethodSource("idempotencyInvariantCases")
    @DisplayName("DDT: Idempotency Invariant - Repeated Operations Same Effect")
    void idempotencyInvariant_RepeatedOperationsSameEffect(String operation, UUID providerId) {
        // Arrange
        PaymentProvider provider = createPaymentProvider(providerId, "Test Provider", true);
        
        switch (operation) {
            case "toggle":
                when(paymentGateway.findById(providerId)).thenReturn(Optional.of(provider));
                when(paymentGateway.save(any(PaymentProvider.class))).thenAnswer(invocation -> invocation.getArgument(0));
                
                // Primeira operação
                Optional<PaymentProvider> firstToggle = paymentSettingsService.toggle(providerId, false);
                assertTrue(firstToggle.isPresent());
                assertFalse(firstToggle.get().getEnabled());
                
                // Segunda operação (mesmo estado)
                when(paymentGateway.findById(providerId)).thenReturn(Optional.of(firstToggle.get()));
                Optional<PaymentProvider> secondToggle = paymentSettingsService.toggle(providerId, false);
                assertTrue(secondToggle.isPresent());
                assertFalse(secondToggle.get().getEnabled());
                break;
                
            case "update":
                when(paymentGateway.findById(providerId)).thenReturn(Optional.of(provider));
                when(paymentGateway.save(any(PaymentProvider.class))).thenAnswer(invocation -> invocation.getArgument(0));
                
                PaymentProvider updateData = createPaymentProvider(providerId, "Updated Name", true);
                
                // Primeira atualização
                Optional<PaymentProvider> firstUpdate = paymentSettingsService.update(providerId, updateData);
                assertTrue(firstUpdate.isPresent());
                assertEquals("Updated Name", firstUpdate.get().getName());
                
                // Segunda atualização com mesmos dados
                Optional<PaymentProvider> secondUpdate = paymentSettingsService.update(providerId, updateData);
                assertTrue(secondUpdate.isPresent());
                assertEquals("Updated Name", secondUpdate.get().getName());
                break;
        }
    }

    static Stream<Arguments> idempotencyInvariantCases() {
        UUID providerId = UUID.randomUUID();
        return Stream.of(
            Arguments.of("toggle", providerId),
            Arguments.of("update", providerId)
        );
    }

    // Helper methods
    private static PaymentProvider createPaymentProvider(UUID id, String name, boolean enabled) {
        PaymentProvider provider = new PaymentProvider();
        provider.setId(id);
        provider.setName(name);
        provider.setEnabled(enabled);
        provider.setConfig(new PaymentConfig("pk_" + name.toLowerCase().replace(" ", "_"), 
                                           "sk_test_" + id.toString().substring(0, 8),
                                           "hook_" + name.toLowerCase().replace(" ", "_"),
                                           true));
        return provider;
    }
    
    private static PaymentProvider createPaymentProviderWithNullConfig(UUID id) {
        PaymentProvider provider = new PaymentProvider();
        provider.setId(id);
        provider.setName("Provider with Null Config");
        provider.setEnabled(true);
        provider.setConfig(null);
        return provider;
    }
}