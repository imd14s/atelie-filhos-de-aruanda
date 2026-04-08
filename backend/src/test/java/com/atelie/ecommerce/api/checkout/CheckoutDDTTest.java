package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.application.dto.checkout.CheckoutItemRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(authorities = {"ROLE_CUSTOMER"})
public class CheckoutDDTTest {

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

    private static Stream<Arguments> provideCheckoutScenarios() {
        return Stream.of(
            Arguments.of(
                "pix", "pix", "pending", HttpStatus.CREATED
            ),
            Arguments.of(
                "card", "visa", "approved", HttpStatus.CREATED
            )
        );
    }

    @ParameterizedTest
    @MethodSource("provideCheckoutScenarios")
    void processCheckout_DDT(String method, String type, String expectedPaymentStatus, HttpStatus expectedHttpStatus) throws Exception {
        UUID productId = UUID.randomUUID();
        CheckoutItemRequest item = new CheckoutItemRequest(productId, null, 1);
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios"
        );
        CheckoutProcessRequest request = new CheckoutProcessRequest(
                "João", "joao@test.com", method, type, "token_123", null, 
                "12345678909", "CPF", 1, List.of(item), shipping, 
                null, BigDecimal.ZERO, false, null, null, null, null, null, "11999998888", null
        );

        Order mockOrder = Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .totalAmount(new BigDecimal("100.00"))
                .items(List.of())
                .shippingCost(BigDecimal.ZERO)
                .discount(BigDecimal.ZERO)
                .build();

        com.atelie.ecommerce.domain.payment.model.PaymentResponse mockPayment = 
            new com.atelie.ecommerce.domain.payment.model.PaymentResponse(
                expectedPaymentStatus, "MERCADOPAGO", new BigDecimal("100.00"), false, 
                new com.atelie.ecommerce.domain.payment.model.PaymentMetadata(
                    method.equals("pix") ? "qr_pix" : null, null, expectedPaymentStatus, null, null, null)
            );

        when(mpCustomerClient.getOrCreateCustomerId(any(UUID.class))).thenReturn("cust_123");
        when(orderService.createOrder(any(), any())).thenReturn(mockOrder);
        when(paymentService.processPayment(any())).thenReturn(mockPayment);

        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(expectedHttpStatus.value()))
                .andExpect(jsonPath("$.payment.status").value(expectedPaymentStatus));
    }
}
