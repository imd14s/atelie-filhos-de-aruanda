package com.atelie.ecommerce.api.shipping;

import com.atelie.ecommerce.application.dto.shipping.ShippingQuoteRequest;
import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.security.test.context.support.WithMockUser;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(authorities = {"ROLE_CUSTOMER"})
public class ShippingDDTTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ServiceProviderGateway providerGateway;

    @MockBean
    private ServiceOrchestrator orchestrator;

    private static Stream<Arguments> provideShippingScenarios() {
        return Stream.of(
            // Scenario 1: Success with one provider
            Arguments.of(
                "01001000", 
                new BigDecimal("100.00"), 
                List.of(ServiceProvider.builder().code("CORREIOS").name("Correios").enabled(true).serviceType(com.atelie.ecommerce.domain.service.model.ServiceType.SHIPPING).build()),
                new ServiceResult(true, "CORREIOS", Map.of("eligible", true, "cost", 25.50, "delivery_time", 5), null),
                200,
                "$.shippingCost", 25.5
            ),
            // Scenario 2: No providers enabled
            Arguments.of(
                "01001000", 
                new BigDecimal("100.00"), 
                List.of(),
                null,
                200,
                "$.provider", "CONFIG_MISSING"
            ),
            // Scenario 3: Provider returns non-eligible
            Arguments.of(
                "01001000", 
                new BigDecimal("100.00"), 
                List.of(ServiceProvider.builder().code("J3FLEX").name("J3 Flex").enabled(true).serviceType(com.atelie.ecommerce.domain.service.model.ServiceType.SHIPPING).build()),
                new ServiceResult(true, "J3FLEX", Map.of("eligible", false), null),
                200,
                "$.eligible", false
            )
        );
    }

    @ParameterizedTest
    @MethodSource("provideShippingScenarios")
    void shippingQuote_DDT(String cep, BigDecimal subtotal, List<ServiceProvider> providers, 
                          ServiceResult orchestratorResult, int expectedStatus, 
                          String jsonPath, Object expectedValue) throws Exception {
        
        when(providerGateway.findEnabledByTypeOrdered(any())).thenReturn(providers);
        
        if (orchestratorResult != null && !providers.isEmpty()) {
            when(orchestrator.executeWithProvider(eq(providers.get(0)), any(), eq("PRODUCTION")))
                .thenReturn(orchestratorResult);
        }

        ShippingQuoteRequest request = new ShippingQuoteRequest();
        request.setCep(cep);
        request.setSubtotal(subtotal);
        request.setItems(List.of());

        mockMvc.perform(post("/api/shipping/quotes")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath(jsonPath).value(expectedValue));
    }
}
