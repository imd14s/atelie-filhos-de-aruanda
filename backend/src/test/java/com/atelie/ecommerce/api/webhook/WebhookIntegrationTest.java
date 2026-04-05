package com.atelie.ecommerce.api.webhook;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class WebhookIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private com.atelie.ecommerce.domain.service.port.ServiceProviderConfigGateway configGateway;

    @MockBean
    private com.atelie.ecommerce.application.service.order.OrderService orderService;

    @MockBean
    private com.atelie.ecommerce.application.service.payment.PaymentService paymentService;

    @Test
    void mercadoPagoWebhook_ShouldProcessOrIgnore() throws Exception {
        String webhookSecret = "test_secret_123";
        java.util.Optional<String> mockJson = java.util.Optional.of("{\"mode\":\"production\",\"production_credentials\":{\"webhookSecret\":\"" + webhookSecret + "\"}}");
        org.mockito.Mockito.when(configGateway.findConfigJson("MERCADO_PAGO", "PRODUCTION")).thenReturn(mockJson);

        Map<String, Object> payload = Map.of(
                "action", "payment.created",
                "data", Map.of("id", "123456"),
                "live_mode", true);

        String requestId = "test-request-id-001";
        String ts = String.valueOf(System.currentTimeMillis() / 1000);
        String dataId = "123456"; // data.id do payload

        // Gerar HMAC SHA256 com o manifest correto
        String manifest = "id:" + dataId + ";request-id:" + requestId + ";ts:" + ts + ";";
        Mac sha256HMAC = Mac.getInstance("HmacSHA256");
        sha256HMAC.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }

        String xSignature = "ts=" + ts + ",v1=" + hexString;

        org.mockito.Mockito.when(paymentService.findByExternalId(dataId, true)).thenReturn(null);

        mockMvc.perform(post("/api/webhooks/mercadopago")
                .header("x-signature", xSignature)
                .header("x-request-id", requestId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isOk());
    }

    @Test
    void mercadoPagoWebhook_ShouldReject_WithoutSignature() throws Exception {
        String webhookSecret = "test_secret_123";
        java.util.Optional<String> mockJson = java.util.Optional.of("{\"mode\":\"production\",\"production_credentials\":{\"webhookSecret\":\"" + webhookSecret + "\"}}");
        org.mockito.Mockito.when(configGateway.findConfigJson("MERCADO_PAGO", "PRODUCTION")).thenReturn(mockJson);

        Map<String, Object> payload = Map.of(
                "action", "payment.created",
                "data", Map.of("id", "123456"));

        // Sem headers de assinatura → deve retornar 403
        mockMvc.perform(post("/api/webhooks/mercadopago")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isForbidden());
    }
}

