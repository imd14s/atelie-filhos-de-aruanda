package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.api.checkout.dto.CheckoutItemRequest;
import com.atelie.ecommerce.api.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.api.checkout.dto.CheckoutShippingRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class CheckoutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @org.springframework.boot.test.mock.mockito.MockBean
    private com.atelie.ecommerce.application.service.order.OrderService orderService;

    @org.springframework.boot.test.mock.mockito.MockBean
    private com.atelie.ecommerce.application.service.payment.PaymentService paymentService;

    @org.springframework.boot.test.mock.mockito.MockBean
    private com.atelie.ecommerce.application.service.payment.MercadoPagoCustomerClient mpCustomerClient;

    @Test
    @org.springframework.security.test.context.support.WithMockUser(username = "user", authorities = {"ROLE_CUSTOMER"})
    void process_ShouldReturnStatusBadRequest_WhenItemsMissing() throws Exception {
        // DTO sem items → validação deve rejeitar com 400
        CheckoutProcessRequest request = new CheckoutProcessRequest(
                "Test Customer",
                "test@email.com",
                "pix",
                null,
                null, 
                null, 
                null, 
                null, // customerDocumentType
                1,    // installments 
                null, // items = null → @NotNull violado
                null, null, null, null, null, null, null, null, null, null, null
        );

        mockMvc.perform(post("/api/checkout/process")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(username = "user", authorities = {"ROLE_CUSTOMER"})
    void process_ShouldReturnStatusBadRequest_WhenCustomerNameMissing() throws Exception {
        CheckoutItemRequest item = new CheckoutItemRequest(UUID.randomUUID(), null, 1);
        CheckoutProcessRequest request = new CheckoutProcessRequest(
                "", // customerName blank → @NotBlank violado
                "test@email.com",
                "pix",
                null,
                null, 
                null, 
                null, 
                null, // customerDocumentType
                1,    // installments
                List.of(item),
                null, null, null, null, null, null, null, null, null, null, null
        );

        mockMvc.perform(post("/api/checkout/process")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
