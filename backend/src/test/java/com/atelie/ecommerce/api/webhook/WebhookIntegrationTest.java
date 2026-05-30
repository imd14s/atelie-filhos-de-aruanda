package com.atelie.ecommerce.api.webhook;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {"app.mercadopago.webhook-secret=test_secret_123", "app.mercadopago.mode=production"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class WebhookIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private com.atelie.ecommerce.application.service.order.OrderService orderService;

	@MockBean
	private com.atelie.ecommerce.application.service.payment.PaymentService paymentService;

	@Test
	void mercadoPagoWebhook_ShouldProcessOrIgnore() throws Exception {
		String webhookSecret = "test_secret_123";

		Map<String, Object> payload = Map.of("action", "payment.created", "data", Map.of("id", "123456"), "live_mode",
				true);

		String requestId = "test-request-id-001";
		String ts = String.valueOf(System.currentTimeMillis() / 1000);
		String dataId = "123456"; // data.id do payload

		// Gerar HMAC SHA256 com o manifest correto (normalizado como o MP)
		String normalizedDataId = dataId.trim().toLowerCase();
		String normalizedRequestId = requestId.trim();
		String normalizedTs = ts.trim();
		String manifest = "id:" + normalizedDataId + ";request-id:" + normalizedRequestId + ";ts:" + normalizedTs + ";";
		Mac sha256HMAC = Mac.getInstance("HmacSHA256");
		sha256HMAC.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
		StringBuilder hexString = new StringBuilder();
		for (byte b : hashBytes) {
			String hex = Integer.toHexString(0xff & b);
			if (hex.length() == 1)
				hexString.append('0');
			hexString.append(hex);
		}

		String xSignature = "ts=" + ts + ",v1=" + hexString;

		org.mockito.Mockito.when(paymentService.findByExternalId(dataId, true)).thenReturn(null);

		mockMvc.perform(
				post("/api/webhooks/mercadopago").header("x-signature", xSignature).header("x-request-id", requestId)
						.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(payload)))
				.andExpect(status().isOk());
	}

	@Test
	void mercadoPagoWebhook_ShouldAck_WithoutSignature_ZeroTrust() throws Exception {
		Map<String, Object> payload = Map.of("action", "payment.created", "data", Map.of("id", "123456"),
				"live_mode", true);

		org.mockito.Mockito.when(paymentService.findByExternalId("123456", true)).thenReturn(null);

		mockMvc.perform(post("/api/webhooks/mercadopago").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(payload))).andExpect(status().isOk());

		org.mockito.Mockito.verify(paymentService).findByExternalId("123456", true);
	}

	@Test
	void mercadoPagoWebhook_DuplicateEvent_OnlyProcessedOnce() throws Exception {
		String webhookSecret = "test_secret_123";
		Map<String, Object> payload = Map.of("action", "payment.created", "data", Map.of("id", "999111"),
				"live_mode", true);
		String requestId = "test-request-dup-001";
		String ts = String.valueOf(System.currentTimeMillis() / 1000);
		String dataId = "999111";

		String manifest = "id:" + dataId + ";request-id:" + requestId + ";ts:" + ts + ";";
		Mac sha256HMAC = Mac.getInstance("HmacSHA256");
		sha256HMAC.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		byte[] hashBytes = sha256HMAC.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
		StringBuilder hexString = new StringBuilder();
		for (byte signByte : hashBytes) {
			String hex = Integer.toHexString(0xff & signByte);
			if (hex.length() == 1)
				hexString.append('0');
			hexString.append(hex);
		}
		String xSignature = "ts=" + ts + ",v1=" + hexString;

		java.util.UUID orderId = java.util.UUID.randomUUID();
		com.atelie.ecommerce.domain.payment.model.TransactionResult txResult = mock(
				com.atelie.ecommerce.domain.payment.model.TransactionResult.class);
		org.mockito.Mockito.when(txResult.isError()).thenReturn(false);
		org.mockito.Mockito.when(txResult.getExternalReference()).thenReturn(orderId.toString());
		org.mockito.Mockito.when(txResult.getAmount()).thenReturn(new java.math.BigDecimal("100.00"));
		org.mockito.Mockito.when(txResult.getStatus()).thenReturn("approved");
		org.mockito.Mockito.when(paymentService.findByExternalId(dataId, true)).thenReturn(txResult);

		// 1st call processes; 2nd call is deduped at the controller and returns 200 with no side effects.
		mockMvc.perform(post("/api/webhooks/mercadopago")
				.header("x-signature", xSignature).header("x-request-id", requestId)
				.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(payload)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/webhooks/mercadopago")
				.header("x-signature", xSignature).header("x-request-id", requestId)
				.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(payload)))
				.andExpect(status().isOk());

		org.mockito.Mockito.verify(orderService, org.mockito.Mockito.times(1))
				.processPaymentNotification(eq(orderId), org.mockito.ArgumentMatchers.any(),
						eq("approved"), eq(dataId));
	}
}
