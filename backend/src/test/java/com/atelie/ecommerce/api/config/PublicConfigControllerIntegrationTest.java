package com.atelie.ecommerce.api.config;

import com.atelie.ecommerce.application.service.config.PublicConfigService;
import com.atelie.ecommerce.application.service.config.dto.AnalyticsConfigResponse;
import com.atelie.ecommerce.application.service.config.dto.MercadoPagoConfigResponse;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("[DDT] PublicConfigController - Integration Tests")
class PublicConfigControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PublicConfigService publicConfigService;

    @MockBean
    private PaymentService paymentService;

    @Test
    @DisplayName("[CF] Get Mercado Pago public key should return public key")
    void getMercadoPagoPublicKey_ShouldReturnKey() throws Exception {
        MercadoPagoConfigResponse mockResponse = new MercadoPagoConfigResponse(false, "MP_PUBLIC_KEY");

        when(publicConfigService.getMercadoPagoPublicKey()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/config/public/mercado-pago/public-key"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.publicKey").value("MP_PUBLIC_KEY"))
            .andExpect(jsonPath("$.disabled").value(false));
    }

    @Test
    @DisplayName("[CF] Get analytics config should return GA4 and Google Ads IDs")
    void getAnalyticsConfig_ShouldReturnConfig() throws Exception {
        AnalyticsConfigResponse mockResponse = new AnalyticsConfigResponse(true, "GA4-12345", true, "AW-67890");

        when(publicConfigService.getAnalyticsConfig()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/config/public/analytics"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ga4Enabled").value(true))
            .andExpect(jsonPath("$.ga4MeasurementId").value("GA4-12345"))
            .andExpect(jsonPath("$.adsEnabled").value(true))
            .andExpect(jsonPath("$.adsConversionId").value("AW-67890"));
    }

    @Test
    @DisplayName("[CF] Get installments with valid amount should return options")
    void getInstallments_ValidAmount_ShouldReturnOptions() throws Exception {
        TransactionResult mockResult = TransactionResult.builder()
            .error(false)
            .rawPayload(Map.of("installments", java.util.List.of(
                Map.of("payment_method_id", "credit_card", "payer_costs", java.util.List.of())
            )))
            .build();

        when(paymentService.getInstallments(new BigDecimal("100.00"), "123456", "credit_card"))
            .thenReturn(mockResult);

        mockMvc.perform(get("/api/config/public/mercado-pago/installments")
                .param("amount", "100.00")
                .param("bin", "123456")
                .param("paymentMethodId", "credit_card"))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("[FE] Get installments with error result should return bad request")
    void getInstallments_ErrorResult_ShouldReturnBadRequest() throws Exception {
        TransactionResult errorResult = TransactionResult.builder()
            .error(true)
            .errorMessage("Invalid request")
            .build();

        when(paymentService.getInstallments(new BigDecimal("100.00"), "123456", "credit_card"))
            .thenReturn(errorResult);

        mockMvc.perform(get("/api/config/public/mercado-pago/installments")
                .param("amount", "100.00")
                .param("bin", "123456")
                .param("paymentMethodId", "credit_card"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[BC] Get installments with null bin should work")
    void getInstallments_NullBin_ShouldWork() throws Exception {
        TransactionResult mockResult = TransactionResult.builder()
            .error(false)
            .rawPayload(Map.of("installments", java.util.List.of()))
            .build();

        when(paymentService.getInstallments(new BigDecimal("50.00"), null, null))
            .thenReturn(mockResult);

        mockMvc.perform(get("/api/config/public/mercado-pago/installments")
                .param("amount", "50.00"))
            .andExpect(status().isOk());
    }

    @Test
    @DisplayName("[SA] Public endpoints should be accessible without authentication")
    void publicEndpoints_Unauthenticated_ShouldSucceed() throws Exception {
        MercadoPagoConfigResponse mockResponse = new MercadoPagoConfigResponse(true, "TEST_KEY");
        when(publicConfigService.getMercadoPagoPublicKey()).thenReturn(mockResponse);

        mockMvc.perform(get("/api/config/public/mercado-pago/public-key"))
            .andExpect(status().isOk());

        AnalyticsConfigResponse analyticsResponse = new AnalyticsConfigResponse(false, null, false, null);
        when(publicConfigService.getAnalyticsConfig()).thenReturn(analyticsResponse);

        mockMvc.perform(get("/api/config/public/analytics"))
            .andExpect(status().isOk());
    }
}