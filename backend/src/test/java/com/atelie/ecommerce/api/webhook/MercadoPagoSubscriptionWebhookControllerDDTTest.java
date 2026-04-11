package com.atelie.ecommerce.api.webhook;

import com.atelie.ecommerce.application.service.payment.MercadoPagoSecurityService;
import com.atelie.ecommerce.application.service.subscription.SubscriptionRenewalService;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DDT Suite for MercadoPagoSubscriptionWebhookController.
 * Validates security (X-Signature), business topics (created, updated, cancelled, payment),
 * and performance optimizations (indexed repository calls).
 */
@WebMvcTest(MercadoPagoSubscriptionWebhookController.class)
@ActiveProfiles("test")
@WithMockUser(roles = "ADMIN")
@DisplayName("DDT: Webhook de Assinaturas Mercado Pago")
class MercadoPagoSubscriptionWebhookControllerDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JpaSubscriptionRepository subscriptionRepository;

    @MockBean
    private SubscriptionRenewalService renewalService;

    @MockBean
    private MercadoPagoSecurityService securityService;

    @MockBean
    private io.micrometer.core.instrument.MeterRegistry meterRegistry;

    @MockBean
    private com.atelie.ecommerce.infrastructure.security.TokenProvider tokenProvider;

    @MockBean
    private com.atelie.ecommerce.infrastructure.security.CustomUserDetailsService userDetailsService;

    @Autowired
    private ObjectMapper objectMapper;

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("provideWebhookScenarios")
    @DisplayName("Processamento de cenários de Webhook")
    void handleWebhook_Scenarios(WebhookScenario scenario) throws Exception {
        // Mock Security
        when(securityService.validateSignature(anyString(), anyString(), anyString()))
            .thenReturn(scenario.isSignatureValid());

        // Mock Repository
        if (scenario.isSignatureValid()) {
            SubscriptionEntity entity = new SubscriptionEntity();
            entity.setId(UUID.randomUUID());
            entity.setMercadoPagoSubscriptionId(scenario.mpId());
            
            if (scenario.topic().contains("created")) {
                when(subscriptionRepository.findById(any(UUID.class))).thenReturn(Optional.of(entity));
            } else {
                when(subscriptionRepository.findByMercadoPagoSubscriptionId(anyString())).thenReturn(Optional.of(entity));
            }
        }

        mockMvc.perform(post("/api/webhooks/mercado-pago/subscription")
                .header("x-signature", "ts=123,v1=abc")
                .header("x-request-id", "req-123")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(scenario.payload()))
                .andExpect(status().is(scenario.expectedStatus()))
                .andExpect(scenario.isSignatureValid() ? 
                    jsonPath("$.status").value("received") : 
                    jsonPath("$.error").value("Invalid signature"));

        if (scenario.isSignatureValid() && scenario.shouldPersist()) {
            verify(subscriptionRepository, atLeastOnce()).save(any());
        }
    }

    static Stream<WebhookScenario> provideWebhookScenarios() {
        return Stream.of(
            new WebhookScenario(
                "T01: Assinatura Criada (Novo Formato)",
                "subscription.created", "sub_001",
                "{\"action\": \"subscription.created\", \"data\": {\"id\": \"sub_001\"}, \"external_reference\": \"724dd631-f92a-43cf-8777-6ef18400037a\"}",
                true, 200, true
            ),
            new WebhookScenario(
                "T02: Assinatura Atualizada - Ativa",
                "subscription.updated", "sub_001",
                "{\"action\": \"subscription.updated\", \"data\": {\"id\": \"sub_001\"}, \"status\": \"authorized\"}",
                true, 200, true
            ),
            new WebhookScenario(
                "T03: Assinatura Cancelada",
                "subscription.cancelled", "sub_001",
                "{\"action\": \"subscription.cancelled\", \"data\": {\"id\": \"sub_001\"}}",
                true, 200, true
            ),
            new WebhookScenario(
                "T04: Pagamento de Assinatura",
                "payment", "sub_001",
                "{\"action\": \"payment\", \"data\": {\"id\": \"pay_999\"}, \"subscription_id\": \"sub_001\", \"status\": \"approved\"}",
                true, 200, true
            ),
            new WebhookScenario(
                "T05: Assinatura Legada (v1)",
                "subscription.updated", "sub_v1",
                "{\"topic\": \"subscription.updated\", \"id\": \"sub_v1\", \"status\": \"active\"}",
                true, 200, true
            ),
            new WebhookScenario(
                "T06: Assinatura Inválida (HMAC Mismatch)",
                "any", "sub_bad",
                "{\"action\": \"subscription.updated\", \"data\": {\"id\": \"sub_bad\"}}",
                false, 403, false
            ),
            new WebhookScenario(
                "T07: Tópico Desconhecido",
                "unknown.event", "sub_001",
                "{\"action\": \"unknown.event\", \"data\": {\"id\": \"sub_001\"}}",
                true, 200, false
            )
        );
    }

    record WebhookScenario(
        String description,
        String topic,
        String mpId,
        String payload,
        boolean isSignatureValid,
        int expectedStatus,
        boolean shouldPersist
    ) {}
}
