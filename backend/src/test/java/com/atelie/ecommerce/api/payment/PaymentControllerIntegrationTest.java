package com.atelie.ecommerce.api.payment;

import com.atelie.ecommerce.api.payment.dto.PaymentResponse;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.payment.dto.CreatePixPaymentRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser
@ActiveProfiles("test")
public class PaymentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PaymentService paymentService;

    @Test
    @DisplayName("Deve criar pagamento PIX via Controller")
    void shouldCreatePixPaymentSuccessfully() throws Exception {
        UUID orderId = UUID.randomUUID();
        CreatePixPaymentRequest request = new CreatePixPaymentRequest(orderId, "test@test.com", "12345678909", new BigDecimal("50.00"));
        
        PaymentResponse mockResponse = new PaymentResponse(
                "pending", "MERCADOPAGO", new BigDecimal("50.00"), false, 
                Map.of("qr_code", "pix-raw-data", "external_id", "pay-123")
        );

        when(paymentService.createPixPayment(any(CreatePixPaymentRequest.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/api/payments/pix")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("pending"))
                .andExpect(jsonPath("$.provider").value("MERCADOPAGO"))
                .andExpect(jsonPath("$.amount").value(50.00))
                .andExpect(jsonPath("$.metadata.qr_code").value("pix-raw-data"));
    }
}
