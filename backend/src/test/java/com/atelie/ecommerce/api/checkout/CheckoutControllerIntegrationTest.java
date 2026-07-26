package com.atelie.ecommerce.api.checkout;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.atelie.ecommerce.application.dto.checkout.CheckoutItemRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;
import com.atelie.ecommerce.application.service.checkout.CheckoutValidationService;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.payment.model.PaymentResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(authorities = {"ROLE_CUSTOMER"})
@ActiveProfiles("test")
class CheckoutControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@MockBean
	private OrderService orderService;

	@MockBean
	private PaymentService paymentService;

	@MockBean
	private MercadoPagoCustomerClient mpCustomerClient;

	@MockBean
	private CheckoutValidationService checkoutValidationService;

	@Test
	@DisplayName("Deve processar checkout com sucesso para PIX")
	void shouldProcessCheckoutSuccessfullyForPix() throws Exception {
		UUID productId = UUID.randomUUID();
		CheckoutItemRequest item = new CheckoutItemRequest(productId, null, 1);
CheckoutShippingRequest shipping = new CheckoutShippingRequest("Rua A", "123", null, "Centro", "Cidade", "ST",
                "12345678", BigDecimal.ZERO, "Correios", "MELHOR_ENVIO", "SEDEX", null);
        CheckoutProcessRequest request = new CheckoutProcessRequest("João", "joao@test.com", "pix", "pix", null, null,
                "12345678909", "CPF", 1, List.of(item), shipping, null, BigDecimal.ZERO, false, null, null, null, null,
                null, "11999998888", null);

		Order mockOrder = Order.builder().id(UUID.randomUUID().toString()).status(OrderStatus.PENDING)
				.totalAmount(new BigDecimal("100.00")).customerName("João").customerEmail("joao@test.com")
				.items(java.util.List.of()).shippingCost(BigDecimal.ZERO).discount(BigDecimal.ZERO).build();

		PaymentResponse mockPayment = new PaymentResponse("pending", "MERCADOPAGO", new BigDecimal("100.00"), null, false,
				new com.atelie.ecommerce.domain.payment.model.PaymentMetadata("000201...", null, "pending", null, null, null,
						new com.atelie.ecommerce.domain.payment.model.PaymentMetadata.CardMetadata(null, null, null,
								null, null)));

		when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
		when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
		when(paymentService.processPayment(any())).thenReturn(mockPayment);

		mockMvc.perform(post("/api/checkout").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request))).andExpect(status().isCreated())
				.andExpect(jsonPath("$.orderId").value(mockOrder.getId()))
				.andExpect(jsonPath("$.payment.status").value("pending"))
				.andExpect(jsonPath("$.payment.metadata.qr_code").value("000201..."));
	}

	@Test
	@DisplayName("Deve processar checkout com sucesso para Cartão")
	void shouldProcessCheckoutSuccessfullyForCard() throws Exception {
		UUID productId = UUID.randomUUID();
		CheckoutItemRequest item = new CheckoutItemRequest(productId, null, 1);
CheckoutShippingRequest shipping = new CheckoutShippingRequest("Rua A", "123", null, "Centro", "Cidade", "ST",
                "12345678", BigDecimal.ZERO, "Correios", "MELHOR_ENVIO", "SEDEX", null);
        CheckoutProcessRequest request = new CheckoutProcessRequest("João", "joao@test.com", "card", "visa",
                "token_123", null, "12345678909", "CPF", 1, List.of(item), shipping, null, BigDecimal.ZERO, false, null,
				null, null, null, null, "11999998888", null);

		Order mockOrder = Order.builder().id(UUID.randomUUID().toString()).status(OrderStatus.PENDING)
				.totalAmount(new BigDecimal("100.00")).items(java.util.List.of()).shippingCost(BigDecimal.ZERO)
				.discount(BigDecimal.ZERO).build();

		PaymentResponse mockPayment = new PaymentResponse("approved", "MERCADOPAGO", new BigDecimal("100.00"), null, false,
				new com.atelie.ecommerce.domain.payment.model.PaymentMetadata(null, null, "approved", null, null, null,
						new com.atelie.ecommerce.domain.payment.model.PaymentMetadata.CardMetadata(null, null, null,
								null, null)));

		when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
		when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
		when(paymentService.processPayment(any())).thenReturn(mockPayment);

		mockMvc.perform(post("/api/checkout").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request))).andExpect(status().isCreated())
				.andExpect(jsonPath("$.payment.status").value("approved"));
	}

	@Test
	@DisplayName("Payload: resposta expõe payment.paidAmount (valor cobrado com juros) ao cliente")
	void shouldExposePaidAmountInResponsePayload() throws Exception {
		UUID productId = UUID.randomUUID();
		CheckoutItemRequest item = new CheckoutItemRequest(productId, null, 1);
		CheckoutShippingRequest shipping = new CheckoutShippingRequest("Rua A", "123", null, "Centro", "Cidade", "ST",
				"12345678", BigDecimal.ZERO, "Correios", "MELHOR_ENVIO", "SEDEX", null);
		CheckoutProcessRequest request = new CheckoutProcessRequest("João", "joao@test.com", "card", "visa",
				"token_123", null, "12345678909", "CPF", 2, List.of(item), shipping, null, BigDecimal.ZERO, false, null,
				null, null, null, null, "11999998888", null);

		Order mockOrder = Order.builder().id(UUID.randomUUID().toString()).status(OrderStatus.PAID)
				.totalAmount(new BigDecimal("100.00")).items(java.util.List.of()).shippingCost(BigDecimal.ZERO)
				.discount(BigDecimal.ZERO).build();

		// MP cobra com juros: base 100,00 → paidAmount 110,00 em 2x.
		PaymentResponse mockPayment = new PaymentResponse("approved", "MERCADOPAGO", new BigDecimal("100.00"),
				new BigDecimal("110.00"), false,
				new com.atelie.ecommerce.domain.payment.model.PaymentMetadata(null, null, "approved", "ext-1", null, null,
						null));

		when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
		when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
		when(paymentService.processPayment(any())).thenReturn(mockPayment);

		mockMvc.perform(post("/api/checkout").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request))).andExpect(status().isCreated())
				.andExpect(jsonPath("$.payment.status").value("approved"))
				.andExpect(jsonPath("$.payment.paidAmount").value(110.00));
	}

	@Test
	@DisplayName("Deve retornar erro 400 se o request for inválido")
	void shouldReturnBadRequestForInvalidRequest() throws Exception {
		CheckoutProcessRequest request = new CheckoutProcessRequest(null, null, null, null, null, null, null, null, 1,
				null, null, null, null, null, null, null, null, null, null, null, null);

		mockMvc.perform(post("/api/checkout").contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(request))).andExpect(status().isUnprocessableEntity());
	}
}
