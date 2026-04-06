package com.atelie.ecommerce.api;

import com.atelie.ecommerce.api.shipping.dto.ShippingQuoteRequest;
import com.atelie.ecommerce.api.shipping.dto.ShippingQuoteResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class StorefrontIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private com.atelie.ecommerce.application.service.shipping.ShippingService shippingService;

    @Test
    void healthCheck_ShouldReturnUp() throws Exception {
        mockMvc.perform(get("/api/health")
                        .accept(MediaType.parseMediaType("text/plain;charset=UTF-8")))
                .andExpect(status().isOk())
                .andExpect(content().string("OK"));
    }

    @Test
    void shippingQuote_WithValidData_ShouldReturnQuote() throws Exception {
        ShippingQuoteRequest request = new ShippingQuoteRequest();
        request.setCep("04571010");
        request.setSubtotal(new BigDecimal("100.00"));

        // Mock legitimate response
        ShippingQuoteResponse mockResponse = ShippingQuoteResponse.builder()
                .provider("TestProvider")
                .eligible(true)
                .freeShippingApplied(false)
                .shippingCost(BigDecimal.TEN)
                .freeShippingThreshold(BigDecimal.valueOf(100))
                .build();

        Mockito.when(shippingService.quote(Mockito.anyString(), Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/shipping/quotes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void shippingQuote_InvalidCep_ShouldReturnBadRequest() throws Exception {
        String invalidJson = "{\"zipCode\": \"\", \"items\": []}";

        mockMvc.perform(post("/api/shipping/quotes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
                .andExpect(status().isBadRequest());
    }
}
