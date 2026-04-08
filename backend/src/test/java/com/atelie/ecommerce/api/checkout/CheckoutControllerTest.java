package com.atelie.ecommerce.api.checkout;

import com.atelie.ecommerce.application.dto.checkout.CheckoutItemRequest;
import com.atelie.ecommerce.application.dto.checkout.CheckoutShippingRequest;
import com.atelie.ecommerce.application.service.checkout.CheckoutService;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * DDT: CheckoutControllerTest - Matriz de Validação de API de Checkout.
 * Utiliza SpringBootTest para garantir a integridade da injeção de dependências e segurança.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("DDT: CheckoutController - Matriz de Endpoints")
class CheckoutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CheckoutService checkoutService;

    @DisplayName("DDT: Orquestração de Checkout - Casos de Borda e Validação")
    @ParameterizedTest(name = "{0}: Status={1}")
    @MethodSource("provideCheckoutScenarios")
    @WithMockUser(authorities = "ROLE_CUSTOMER")
    void processOrder_DDT(String scenario, int expectedStatus, com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest request) throws Exception {
        
        if (expectedStatus == 201) {
            CheckoutResult mockResult = new CheckoutResult(
                UUID.randomUUID(), "PENDING", 
                new CheckoutResult.PaymentInfo("pending", "MERCADO_PAGO", "ext-1", null, null, null, null, null)
            );
            when(checkoutService.processCheckout(any(), any())).thenReturn(mockResult);
        }

        mockMvc.perform(post("/api/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(expectedStatus));
    }

    private static Stream<Arguments> provideCheckoutScenarios() {
        return Stream.of(
            Arguments.of("CF-Sucesso", 201, createValidRequest()),
            Arguments.of("FE-NomeVazio", 422, createRequestWithNoName()),
            Arguments.of("FE-ItensVazios", 422, createRequestWithNoItems()),
            Arguments.of("FE-EmailInvalido", 422, createRequestWithInvalidEmail())
        );
    }

    private static com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest createValidRequest() {
        return new com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest(
            "João", "joao@test.com", "pix", "pix_id", "token", "card_id",
            "12345678901", "CPF", 1, 
            List.of(new CheckoutItemRequest(UUID.randomUUID(), null, 1)),
            new CheckoutShippingRequest("Rua A", "123", null, "Centro", "Cidade", "SP", "12345678", BigDecimal.TEN, "serv_1"),
            null, BigDecimal.ZERO, false, null, "src", "med", "cmp", "dev", "11999998888", "123"
        );
    }

    private static com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest createRequestWithNoName() {
        var v = createValidRequest();
        return new com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest(
            "", v.customerEmail(), v.paymentMethod(), v.paymentMethodId(), v.paymentToken(), v.cardId(),
            v.customerDocument(), v.customerDocumentType(), v.installments(), v.items(), v.shipping(),
            v.couponCode(), v.discount(), v.saveCard(), v.issuerId(), v.utm_source(), v.utm_medium(),
            v.utm_campaign(), v.deviceId(), v.customerPhone(), v.securityCode()
        );
    }

    private static com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest createRequestWithNoItems() {
        var v = createValidRequest();
        return new com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest(
            v.customerName(), v.customerEmail(), v.paymentMethod(), v.paymentMethodId(), v.paymentToken(), v.cardId(),
            v.customerDocument(), v.customerDocumentType(), v.installments(), null, v.shipping(),
            v.couponCode(), v.discount(), v.saveCard(), v.issuerId(), v.utm_source(), v.utm_medium(),
            v.utm_campaign(), v.deviceId(), v.customerPhone(), v.securityCode()
        );
    }

    private static com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest createRequestWithInvalidEmail() {
        var v = createValidRequest();
        return new com.atelie.ecommerce.application.dto.checkout.CheckoutProcessRequest(
            v.customerName(), "email-invalido", v.paymentMethod(), v.paymentMethodId(), v.paymentToken(), v.cardId(),
            v.customerDocument(), v.customerDocumentType(), v.installments(), v.items(), v.shipping(),
            v.couponCode(), v.discount(), v.saveCard(), v.issuerId(), v.utm_source(), v.utm_medium(),
            v.utm_campaign(), v.deviceId(), v.customerPhone(), v.securityCode()
        );
    }
}
