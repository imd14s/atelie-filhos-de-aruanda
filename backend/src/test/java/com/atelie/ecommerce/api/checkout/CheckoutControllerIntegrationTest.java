package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

    @Test
    @DisplayName("Deve processar checkout com sucesso para PIX")
    void shouldProcessCheckoutSuccessfullyForPix() throws Exception {
        UUID productId = UUID.randomUUID();
        CreateOrderItemRequest item = new CreateOrderItemRequest(productId, null, 1);
        CreateOrderRequest request = new CreateOrderRequest(
                "STOREFRONT", "ext-1", "João", "joao@test.com",
                List.of(item), "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios", null, "pix", BigDecimal.ZERO, null,
                null, null, null, null, "12345678909", null, 1
        );

        Order mockOrder = Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("100.00"))
                .customerName("João")
                .customerEmail("joao@test.com")
                .build();

        PaymentResponse mockPayment = new PaymentResponse(
                "pending", "MERCADOPAGO", new BigDecimal("100.00"), false, Map.of("qr_code", "000201...")
        );

        when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
        when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
        when(paymentService.processPayment(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(mockPayment);

        mockMvc.perform(post("/api/checkout/process")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(mockOrder.getId()))
                .andExpect(jsonPath("$.payment.status").value("pending"))
                .andExpect(jsonPath("$.payment.metadata.qr_code").value("000201..."));
    }

    @Test
    @DisplayName("Deve processar checkout com sucesso para Cartão")
    void shouldProcessCheckoutSuccessfullyForCard() throws Exception {
        UUID productId = UUID.randomUUID();
        CreateOrderItemRequest item = new CreateOrderItemRequest(productId, null, 1);
        CreateOrderRequest request = new CreateOrderRequest(
                "STOREFRONT", "ext-2", "João", "joao@test.com",
                List.of(item), "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios", null, "card", BigDecimal.ZERO, null,
                null, null, null, null, "12345678909", null, 1
        );

        Order mockOrder = Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("100.00"))
                .build();

        PaymentResponse mockPayment = new PaymentResponse(
                "approved", "MERCADOPAGO", new BigDecimal("100.00"), false, Map.of()
        );

        when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
        when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
        when(paymentService.processPayment(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(mockPayment);

        mockMvc.perform(post("/api/checkout/process")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payment.status").value("approved"));
    }

    @Test
    @DisplayName("Deve retornar erro 400 se o request for inválido")
    void shouldReturnBadRequestForInvalidRequest() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
                null, // source
                null, // externalId
                null, // customerName
                null, // customerEmail
                null, // items
                null, // shippingStreet
                null, // shippingNumber
                null, // shippingComplement
                null, // shippingNeighborhood
                null, // shippingCity
                null, // shippingState
                null, // shippingZipCode
                null, // shippingCost
                null, // shippingProvider
                null, // shippingServiceId
                null, // paymentMethod
                null, // discount
                null, // couponCode
                null, // userId
                null, // utmSource
                null, // utmMedium
                null, // utmCampaign
                null, // customerDocument
                null, // customerPhone
                1     // installments
        );

        mockMvc.perform(post("/api/checkout/process")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
