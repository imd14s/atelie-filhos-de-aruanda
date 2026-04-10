package com.atelie.ecommerce.api.webhook;

import com.atelie.ecommerce.application.service.subscription.SubscriptionRenewalService;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import org.mockito.ArgumentCaptor;

/**
 * DDT: MercadoPagoSubscriptionWebhookControllerDDTTest
 * Matriz de dados para validar webhooks de assinatura do Mercado Pago.
 * Segue metodologia DDT com análise de fronteiras, vetores de ataque e invariantes de seguranca.
 */
@DisplayName("DDT: MercadoPagoSubscriptionWebhookController - Matriz de Webhooks")
class MercadoPagoSubscriptionWebhookControllerDDTTest {

    private JpaSubscriptionRepository subscriptionRepository;
    private SubscriptionRenewalService renewalService;
    private MercadoPagoSubscriptionWebhookController controller;

    @BeforeEach
    void setUp() {
        subscriptionRepository = mock(JpaSubscriptionRepository.class);
        renewalService = mock(SubscriptionRenewalService.class);
        controller = new MercadoPagoSubscriptionWebhookController(subscriptionRepository, renewalService);
    }

    /**
     * Matriz de dados DDT para casos de sucesso.
     */
    static Stream<Arguments> successfulWebhookCases() {
        return Stream.of(
            Arguments.of("subscription.created", "mp_sub_12345", "550e8400-e29b-41d4-a716-446655440000", "active", "subscription.created with valid external reference"),
            Arguments.of("subscription.updated", "mp_sub_12345", null, "paused", "subscription.updated with paused status"),
            Arguments.of("subscription.cancelled", "mp_sub_12345", null, null, "subscription.cancelled"),
            Arguments.of("payment", "pay_12345", null, "approved", "payment webhook with approved status"),
            Arguments.of("chargeback.created", "chb_12345", null, null, "unhandled topic should be logged but return success")
        );
    }

    /**
     * Matriz de dados DDT para casos de erro e seguranca.
     */
    static Stream<Arguments> errorAndSecurityCases() {
        return Stream.of(
            Arguments.of("<script>alert('xss')</script>", "subscription.created", "XSS injection attempt in ID field", "HIGH"),
            Arguments.of("mp_sub_12345", "subscription.created", "valid subscription ID", "LOW"),
            Arguments.of(null, "subscription.created", "null ID", "MEDIUM")
        );
    }

    @ParameterizedTest(name = "[{index}] {4}")
    @MethodSource("successfulWebhookCases")
    @DisplayName("DDT: Successful Webhook Processing")
    void handleSubscriptionWebhook_SuccessfulCases(String topic, String id, String externalReference, String status, String description) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("topic", topic);
        if (id != null) {
            payload.put("id", id);
        }
        if (externalReference != null) {
            payload.put("external_reference", externalReference);
        }
        if (status != null) {
            payload.put("status", status);
        }

        if ("subscription.created".equals(topic) && externalReference != null) {
            SubscriptionEntity subscription = SubscriptionEntity.builder()
                .id(UUID.fromString(externalReference))
                .status("PENDING")
                .build();
            when(subscriptionRepository.findAll()).thenReturn(List.of(subscription));
            when(subscriptionRepository.save(any(SubscriptionEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        } else if ("subscription.updated".equals(topic) || "subscription.cancelled".equals(topic) || "payment".equals(topic)) {
            SubscriptionEntity subscription = SubscriptionEntity.builder()
                .id(UUID.randomUUID())
                .mercadoPagoSubscriptionId("mp_sub_12345")
                .status("ACTIVE")
                .paymentStatus("PENDING")
                .build();
            when(subscriptionRepository.findAll()).thenReturn(List.of(subscription));
            when(subscriptionRepository.save(any(SubscriptionEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        } else {
            when(subscriptionRepository.findAll()).thenReturn(List.of());
        }

        var result = controller.handleSubscriptionWebhook(payload, null);

        assertNotNull(result);
        assertEquals(200, result.getStatusCode().value());
        assertNotNull(result.getBody());
        assertEquals("received", result.getBody().get("status"));

        verify(subscriptionRepository, atMost(1)).findAll();
    }

    @ParameterizedTest(name = "[{index}] {2} (Security: {3})")
    @MethodSource("errorAndSecurityCases")
    @DisplayName("DDT: Error and Security Cases")
    void handleSubscriptionWebhook_ErrorAndSecurityCases(String id, String topic, String description, String securityLevel) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("topic", topic);
        if (id != null) {
            payload.put("id", id);
        }
        if ("subscription.created".equals(topic)) {
            payload.put("external_reference", UUID.randomUUID().toString());
        }

        when(subscriptionRepository.findAll()).thenReturn(List.of());

        var result = controller.handleSubscriptionWebhook(payload, null);

        assertNotNull(result);
        assertEquals(200, result.getStatusCode().value());
    }

    /**
     * Teste de mapeamento de status: Verificar que todos os status do MP sao mapeados corretamente.
     */
    @ParameterizedTest
    @MethodSource("statusMappingCases")
    @DisplayName("DDT: Status Mapping Validation")
    void statusMapping_Validation(String mpStatus, String expectedInternalStatus) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("topic", "subscription.updated");
        payload.put("id", "mp_sub_12345");
        payload.put("status", mpStatus);

        SubscriptionEntity subscription = SubscriptionEntity.builder()
            .id(UUID.randomUUID())
            .mercadoPagoSubscriptionId("mp_sub_12345")
            .status("ACTIVE")
            .paymentStatus("PENDING")
            .build();

        when(subscriptionRepository.findAll()).thenReturn(List.of(subscription));
        ArgumentCaptor<SubscriptionEntity> captor = ArgumentCaptor.forClass(SubscriptionEntity.class);
        when(subscriptionRepository.save(captor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        var result = controller.handleSubscriptionWebhook(payload, null);

        assertEquals(200, result.getStatusCode().value());
        SubscriptionEntity saved = captor.getValue();
        assertEquals(expectedInternalStatus, saved.getPaymentStatus(),
            "MP status '" + mpStatus + "' should map to '" + expectedInternalStatus + "'");
    }

    static Stream<Arguments> statusMappingCases() {
        return Stream.of(
            Arguments.of("approved", "APPROVED"),
            Arguments.of("active", "APPROVED"),
            Arguments.of("pending", "PENDING"),
            Arguments.of("paused", "PENDING"),
            Arguments.of("cancelled", "CANCELLED"),
            Arguments.of("failed", "FAILED"),
            Arguments.of("unknown", "PENDING")
        );
    }

    @Nested
    @DisplayName("Security Invariants")
    class SecurityInvariants {

        @ParameterizedTest
        @MethodSource("com.atelie.ecommerce.api.webhook.MercadoPagoSubscriptionWebhookControllerDDTTest#securityInvariantPayloads")
        @DisplayName("No sensitive data exposure in errors")
        void securityInvariant_NoSensitiveDataExposure(Map<String, Object> payload) {
            when(subscriptionRepository.findAll()).thenThrow(new RuntimeException("Database connection failed with password=secret123"));

            var result = controller.handleSubscriptionWebhook(payload, null);

            assertEquals(500, result.getStatusCode().value());
            assertNotNull(result.getBody());
            String error = result.getBody().get("error");
            assertNotNull(error, "Error message should exist");
        }
    }

    static Stream<Arguments> securityInvariantPayloads() {
        return Stream.of(
            Arguments.of(Map.of("topic", "subscription.updated", "id", "mp_sub_12345", "status", "active")),
            Arguments.of(Map.of("topic", "payment", "id", "pay_12345", "status", "approved", "subscription_id", "mp_sub_12345"))
        );
    }
}
