package com.atelie.ecommerce.api.payment;

import com.atelie.ecommerce.application.dto.checkout.CheckoutItemRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutResult;
import com.atelie.ecommerce.application.service.checkout.CheckoutService;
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
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(authorities = "ROLE_CUSTOMER")
@ActiveProfiles("test")
public class PaymentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CheckoutService checkoutService;

    @Test
    @DisplayName("Deve processar checkout via Controller unificado (PIX)")
    void shouldProcessCheckoutSuccessfully() throws Exception {
        UUID productId = UUID.randomUUID();
        UUID variantId = UUID.randomUUID();
        
        CheckoutItemRequest item = new CheckoutItemRequest(productId, variantId, 1);
        CheckoutShippingRequest shipping = new CheckoutShippingRequest(
                "Rua Teste", "123", null, "Bairro", "Cidade", "SP", "01000-000", 
                new BigDecimal("15.00"), "correios"
        );
        
        CheckoutProcessRequest request = new CheckoutProcessRequest(
                "Test User", "test@test.com", "pix", null, null, null, 
                "12345678909", "CPF", 1, List.of(item), shipping, 
                null, BigDecimal.ZERO, false, null, null, null, null, null, "11999998888", null
        );
        
        CheckoutResult.PaymentInfo paymentInfo = new CheckoutResult.PaymentInfo(
                "pending", "MERCADOPAGO", "pay-123", "pix-raw-data", null, null, null, 1
        );
        CheckoutResult result = new CheckoutResult(UUID.randomUUID(), "PENDING", paymentInfo);

        when(checkoutService.processCheckout(any(com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest.class), any())).thenReturn(result);

        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.payment.provider").value("MERCADOPAGO"))
                .andExpect(jsonPath("$.payment.metadata.qr_code").value("pix-raw-data"));
    }
}
