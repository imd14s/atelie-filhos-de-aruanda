package com.atelie.ecommerce.api.webhook;

import com.atelie.ecommerce.application.service.subscription.SubscriptionRenewalService;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

/**
 * DDT: MercadoPagoSubscriptionWebhookControllerDDTTest
 * Matriz de dados para validar webhooks de assinatura do Mercado Pago.
 * Segue metodologia DDT com análise de fronteiras, vetores de ataque e invariantes de segurança.
 */
@ExtendWith(SpringExtension.class)
@WebMvcTest(MercadoPagoSubscriptionWebhookController.class)
@DisplayName("DDT: MercadoPagoSubscriptionWebhookController - Matriz de Webhooks")
class MercadoPagoSubscriptionWebhookControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private JpaSubscriptionRepository subscriptionRepository;

    @MockBean
    private SubscriptionRenewalService renewalService;

    /**
     * Matriz de dados DDT para casos de sucesso.
     * Cada entrada contém: payload, expectedStatus, description
     */
    static Stream<Arguments> successfulWebhookCases() {
        return Stream.of(
            // subscription.created - Caminho feliz
            Arguments.of(
                Map.of(
                    "topic", "subscription.created",
                    "id", "mp_sub_12345",
                    "external_reference", "550e8400-e29b-41d4-a716-446655440000",
                    "status", "active"
                ),
                "received",
                "subscription.created with valid external reference"
            ),
            // subscription.updated - Status transition
            Arguments.of(
                Map.of(
                    "topic", "subscription.updated",
                    "id", "mp_sub_12345",
                    "status", "paused"
                ),
                "received",
                "subscription.updated with paused status"
            ),
            // subscription.cancelled
            Arguments.of(
                Map.of(
                    "topic", "subscription.cancelled",
                    "id", "mp_sub_12345"
                ),
                "received",
                "subscription.cancelled"
            ),
            // payment - Approved
            Arguments.of(
                Map.of(
                    "topic", "payment",
                    "id", "pay_12345",
                    "status", "approved",
                    "subscription_id", "mp_sub_12345"
                ),
                "received",
                "payment webhook with approved status"
            ),
            // payment - Pending
            Arguments.of(
                Map.of(
                    "topic", "payment",
                    "id", "pay_12346",
                    "status", "pending",
                    "subscription_id", "mp_sub_12345"
                ),
                "received",
                "payment webhook with pending status"
            ),
            // Topic não tratado (deve ser ignorado com log warning)
            Arguments.of(
                Map.of(
                    "topic", "chargeback.created",
                    "id", "chb_12345"
                ),
                "received",
                "unhandled topic should be logged but return success"
            )
        );
    }

    /**
     * Matriz de dados DDT para casos de erro e segurança.
     * Cada entrada contém: payload, expectedErrorType, description, securityLevel
     */
    static Stream<Arguments> errorAndSecurityCases() {
        return Stream.of(
            // Payload malicioso - Injection attempt
            Arguments.of(
                Map.of(
                    "topic", "subscription.created",
                    "id", "<script>alert('xss')</script>",
                    "external_reference", "550e8400-e29b-41d4-a716-446655440000"
                ),
                null, // System should handle gracefully
                "XSS injection attempt in ID field",
                "HIGH"
            ),
            // Payload com referência externa inválida (não UUID)
            Arguments.of(
                Map.of(
                    "topic", "subscription.created",
                    "id", "mp_sub_12345",
                    "external_reference", "not-a-uuid"
                ),
                null, // Should be handled gracefully (no subscription found)
                "invalid external reference format",
                "MEDIUM"
            ),
            // Payload vazio
            Arguments.of(
                Map.of(),
                "error",
                "empty payload",
                "MEDIUM"
            ),
            // Payload sem topic
            Arguments.of(
                Map.of("id", "mp_sub_12345"),
                "error",
                "payload missing topic",
                "MEDIUM"
            ),
            // Topic com tipo inválido
            Arguments.of(
                Map.of(
                    "topic", 12345, // número em vez de string
                    "id", "mp_sub_12345"
                ),
                "error",
                "invalid topic type (non-string)",
                "HIGH"
            )
        );
    }

    @ParameterizedTest(name = "[{index}] {2}")
    @MethodSource("successfulWebhookCases")
    @DisplayName("DDT: Successful Webhook Processing")
    void handleSubscriptionWebhook_SuccessfulCases(
            Map<String, Object> payload,
            String expectedStatus,
            String description) throws Exception {
        
        // Arrange
        String subscriptionId = "mp_sub_12345";
        String externalReference = (String) payload.get("external_reference");
        
        if (externalReference != null && externalReference.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            UUID uuid = UUID.fromString(externalReference);
            SubscriptionEntity subscription = new SubscriptionEntity();
            subscription.setId(uuid);
            subscription.setMercadoPagoSubscriptionId(null);
            subscription.setStatus("PENDING");
            
            when(subscriptionRepository.findAll()).thenReturn(List.of(subscription));
            when(subscriptionRepository.save(any(SubscriptionEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        } else if ("subscription.updated".equals(payload.get("topic")) || 
                   "subscription.cancelled".equals(payload.get("topic")) ||
                   ("payment".equals(payload.get("topic")) && payload.get("subscription_id") != null)) {
            
SubscriptionEntity subscription = new SubscriptionEntity();
        subscription.setId(UUID.randomUUID());
        subscription.setMercadoPagoSubscriptionId(subscriptionId);
        subscription.setStatus("ACTIVE");
        subscription.setPaymentStatus("PENDING");
            
            when(subscriptionRepository.findAll()).thenReturn(List.of(subscription));
            when(subscriptionRepository.save(any(SubscriptionEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        } else {
            when(subscriptionRepository.findAll()).thenReturn(List.of());
        }

        // Act & Assert
        mockMvc.perform(post("/api/webhooks/mercado-pago/subscription")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(expectedStatus));
    }

    @ParameterizedTest(name = "[{index}] {2} (Security: {3})")
    @MethodSource("errorAndSecurityCases")
    @DisplayName("DDT: Error and Security Cases")
    void handleSubscriptionWebhook_ErrorAndSecurityCases(
            Map<String, Object> payload,
            String expectedError,
            String description,
            String securityLevel) throws Exception {
        
        // Arrange
        when(subscriptionRepository.findAll()).thenReturn(List.of());

        // Act & Assert
        var result = mockMvc.perform(post("/api/webhooks/mercado-pago/subscription")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)));

        if (expectedError != null) {
            result.andExpect(status().isInternalServerError())
                  .andExpect(jsonPath("$.error").exists());
        } else {
            // Casos de segurança devem ser tratados sem erro (graceful degradation)
            result.andExpect(status().isOk())
                  .andExpect(jsonPath("$.status").value("received"));
        }
    }

    /**
     * Teste de invariante de segurança: Verificar que o sistema não expõe dados sensíveis em erros.
     */
    @ParameterizedTest
    @MethodSource("securityInvariantCases")
    @DisplayName("DDT: Security Invariant - No Sensitive Data Exposure")
    void securityInvariant_NoSensitiveDataExposure(Map<String, Object> payload) throws Exception {
        // Arrange - Simular exceção no processamento
        when(subscriptionRepository.findAll()).thenThrow(new RuntimeException("Database connection failed"));

        // Act & Assert
        mockMvc.perform(post("/api/webhooks/mercado-pago/subscription")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value(not("Database connection failed"))) // Erro não deve expor detalhes internos
                .andExpect(jsonPath("$.error").value(containsString("error"))); // Erro genérico
    }

    static Stream<Arguments> securityInvariantCases() {
        return Stream.of(
            Arguments.of(Map.of("topic", "subscription.created", "id", "mp_sub_12345")),
            Arguments.of(Map.of("topic", "payment", "id", "pay_12345", "subscription_id", "mp_sub_12345"))
        );
    }

    /**
     * Teste de mapeamento de status: Verificar que todos os status do MP são mapeados corretamente.
     */
    @ParameterizedTest
    @MethodSource("statusMappingCases")
    @DisplayName("DDT: Status Mapping Validation")
    void statusMapping_Validation(String mpStatus, String expectedInternalStatus) throws Exception {
        // Arrange
        Map<String, Object> payload = Map.of(
            "topic", "subscription.updated",
            "id", "mp_sub_12345",
            "status", mpStatus
        );

        SubscriptionEntity subscription = new SubscriptionEntity();
        subscription.setId(UUID.randomUUID());
        subscription.setMercadoPagoSubscriptionId("mp_sub_12345");
        subscription.setStatus("ACTIVE");
        subscription.setPaymentStatus("PENDING");

        when(subscriptionRepository.findAll()).thenReturn(List.of(subscription));
        ArgumentCaptor<SubscriptionEntity> captor = ArgumentCaptor.forClass(SubscriptionEntity.class);
        when(subscriptionRepository.save(captor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        mockMvc.perform(post("/api/webhooks/mercado-pago/subscription")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk());

        // Assert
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
            Arguments.of("deleted", "CANCELLED"),
            Arguments.of("failed", "FAILED"),
            Arguments.of("unknown", "PENDING") // Default mapping
        );
    }
}