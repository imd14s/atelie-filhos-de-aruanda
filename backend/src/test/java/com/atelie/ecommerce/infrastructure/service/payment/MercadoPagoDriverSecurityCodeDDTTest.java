package com.atelie.ecommerce.infrastructure.service.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

/**
 * Regressão: o CVV (security_code) NUNCA pode ir para POST /v1/payments.
 *
 * <p>O CVV é consumido na criação do card token (frontend createCardToken para
 * cartão novo; PaymentService.createCardToken para cartão salvo) e fica embutido
 * no token. Enviar {@code security_code} no corpo do pagamento faz o MP responder
 * {@code 400 - "The name of the following parameters is wrong : [security_code]"},
 * que quebrava a finalização de compra com cartão salvo.
 *
 * @see MercadoPagoPaymentDriver
 */
@RestClientTest(MercadoPagoPaymentDriver.class)
@org.springframework.test.context.ActiveProfiles("test")
class MercadoPagoDriverSecurityCodeDDTTest {

	@Autowired
	private MercadoPagoPaymentDriver driver;

	@Autowired
	private MockRestServiceServer server;

	private Map<String, Object> config;

	@BeforeEach
	void setUp() {
		config = new HashMap<>();
	}

	private static final String APPROVED_RESPONSE = """
			{
				"id": 123456789,
				"status": "approved",
				"status_detail": "accredited",
				"payment_method_id": "visa",
				"transaction_amount": 150.00,
				"binary_mode": true
			}
			""";

	@Test
	@DisplayName("[SEC-CODE] token + securityCode -> security_code ausente no payload MP")
	void cardWithToken_ShouldNotForwardSecurityCode() {
		server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
				.andExpect(method(org.springframework.http.HttpMethod.POST))
				.andExpect(jsonPath("$.token").value("tok_visa_123"))
				.andExpect(jsonPath("$.security_code").doesNotExist())
				.andRespond(withSuccess(APPROVED_RESPONSE, MediaType.APPLICATION_JSON));

		Map<String, Object> request = new HashMap<>();
		request.put("orderId", "ORDER-SEC-1");
		request.put("amount", new BigDecimal("150.00"));
		request.put("payment_method_id", "visa");
		request.put("customerEmail", "test@email.com");
		request.put("customerDocument", "12345678909");
		request.put("token", "tok_visa_123");
		request.put("securityCode", "123");
		request.put("installments", 1);

		Map<String, Object> result = driver.execute(request, config);

		assertNotNull(result);
		assertNotNull(result.get("status"));
	}

	@Test
	@DisplayName("[SEC-CODE] cartão salvo (cardId + securityCode) -> security_code ausente no payload MP")
	void savedCardWithCardId_ShouldNotForwardSecurityCode() {
		server.expect(requestTo("https://api.mercadopago.com/v1/payments"))
				.andExpect(method(org.springframework.http.HttpMethod.POST))
				.andExpect(jsonPath("$.security_code").doesNotExist())
				.andRespond(withSuccess(APPROVED_RESPONSE, MediaType.APPLICATION_JSON));

		Map<String, Object> request = new HashMap<>();
		request.put("orderId", "ORDER-SEC-2");
		request.put("amount", new BigDecimal("150.00"));
		request.put("payment_method_id", "visa");
		request.put("customerEmail", "test@email.com");
		request.put("customerDocument", "12345678909");
		request.put("cardId", "card_999");
		request.put("payer_id", "cust_123");
		request.put("securityCode", "456");
		request.put("installments", 1);

		Map<String, Object> result = driver.execute(request, config);

		assertNotNull(result);
		assertNotNull(result.get("status"));
	}
}
