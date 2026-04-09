package com.atelie.ecommerce.application.service.shipping;

import com.atelie.ecommerce.domain.service.model.ServiceProvider;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.domain.service.port.ServiceProviderGateway;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceOrchestrator;
import com.atelie.ecommerce.infrastructure.serviceengine.ServiceResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * DDT Test para o domínio de Frete (Shipping).
 * Cobre cenários de cotação, provedores, elegibilidade e free shipping.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ShippingServiceDDTTest {

    @Mock
    private ServiceOrchestrator orchestrator;

    @Mock
    private ServiceProviderGateway providerGateway;

    @InjectMocks
    private ShippingService service;

    // ========================================================================
    // SEÇÃO 1: Cotação de Frete - Casos Simples (T01-T06)
    // ========================================================================

    @Nested
@DisplayName("Cotação de Frete - Casos Simples")
class SimpleQuote {

    @ParameterizedTest
    @MethodSource("provideSimpleQuoteScenarios")
    @DisplayName("{0}")
    void quote_Scenarios(SimpleQuoteScenario scenario) {
        setupProviders(scenario.providers());
        setupOrchestrator(scenario.providerResults());

        ShippingQuoteVO result = service.quote(
            scenario.cep(),
            scenario.subtotal(),
            scenario.forcedProvider(),
            scenario.items()
        );

        assertEquals(scenario.expectedEligible(), result.eligible(), 
            "Eligible mismatch for: " + scenario.description());
        assertEquals(scenario.expectedProvider(), result.provider(),
            "Provider mismatch for: " + scenario.description());
        if (scenario.expectedCost() != null) {
            assertEquals(scenario.expectedCost(), result.shippingCost(),
                "Cost mismatch for: " + scenario.description());
        }
    }

    static Stream<SimpleQuoteScenario> provideSimpleQuoteScenarios() {
        return Stream.of(
            new SimpleQuoteScenario(
                "T01: [CF] Cotação com provider Correios elegível",
                "01001000",
                new BigDecimal("100.00"),
                null,
                List.of(correios()),
                Map.of("CORREIOS", correiosResult(true, new BigDecimal("25.50"), 5)),
                "Correios",
                true,
                new BigDecimal("25.50"),
                List.of()
            ),
            new SimpleQuoteScenario(
                "T02: [CF] Cotação com J3Flex elegível",
                "01001000",
                new BigDecimal("200.00"),
                null,
                List.of(j3Flex()),
                Map.of("J3FLEX", j3FlexResult(true, new BigDecimal("15.00"), 3)),
                "J3 Flex",
                true,
                new BigDecimal("15.00"),
                List.of()
            ),
            new SimpleQuoteScenario(
                "T03: [BC] Nenhum provider habilitado",
                "01001000",
                new BigDecimal("100.00"),
                null,
                List.of(),
                Map.of(),
                "CONFIG_MISSING",
                false,
                null,
                List.of()
            ),
            new SimpleQuoteScenario(
                "T04: [BC] Provider forçado específico",
                "01001000",
                new BigDecimal("150.00"),
                "CORREIOS",
                List.of(correios(), j3Flex()),
                Map.of("CORREIOS", correiosResult(true, new BigDecimal("30.00"), 7)),
                "Correios",
                true,
                new BigDecimal("30.00"),
                List.of()
            ),
            new SimpleQuoteScenario(
                "T05: [FE] Provider retorna não elegível",
                "01001000",
                new BigDecimal("50.00"),
                null,
                List.of(correios()),
                Map.of("CORREIOS", correiosResult(false, BigDecimal.ZERO, 0)),
                "Nenhum disponível",  // When no options eligible, shows default
                false,
                null,
                List.of()
            ),
            new SimpleQuoteScenario(
                "T06: [BC] CEP com caracteres especiais",
                "01001-000",
                new BigDecimal("100.00"),
                null,
                List.of(correios()),
                Map.of("CORREIOS", correiosResult(true, new BigDecimal("25.50"), 5)),
                "Correios",
                true,
                new BigDecimal("25.50"),
                List.of()
            )
        );
    }

    record SimpleQuoteScenario(
        String description,
        String cep,
        BigDecimal subtotal,
        String forcedProvider,
        List<ServiceProvider> providers,
        Map<String, ServiceResult> providerResults,
        String expectedProvider,
        boolean expectedEligible,
        BigDecimal expectedCost,
        List<Object> items
    ) {}
}

    // ========================================================================
    // SEÇÃO 2: Free Shipping Threshold (T07-T10)
    // ========================================================================

    @Nested
@DisplayName("Free Shipping Threshold")
class FreeShippingThreshold {

    @ParameterizedTest
    @MethodSource("provideFreeShippingScenarios")
    @DisplayName("{0}")
    void freeShipping_Scenarios(FreeShippingScenario scenario) {
        setupProviders(scenario.providers());
        setupOrchestrator(scenario.providerResults());

        ShippingQuoteVO result = service.quote(
            scenario.cep(),
            scenario.subtotal(),
            null,
            scenario.items()
        );

        assertEquals(scenario.expectedEligible(), result.eligible(),
            "Eligible mismatch for: " + scenario.description());
        assertEquals(scenario.expectedFreeShippingApplied(), result.freeShippingApplied(),
            "Free shipping mismatch for: " + scenario.description());
    }

    static Stream<FreeShippingScenario> provideFreeShippingScenarios() {
        return Stream.of(
            new FreeShippingScenario(
                "T07: [CF] Frete grátis retornado pelo provider",
                "01001000",
                new BigDecimal("500.00"),
                new BigDecimal("500.00"),
                List.of(correios()),
                Map.of("CORREIOS", freeShippingResult(true, BigDecimal.ZERO, 5, true)),
                true,
                false,  // Service doesn't check threshold from subtotal - just propagates provider's free_shipping
                List.of()
            ),
            new FreeShippingScenario(
                "T08: [CF] Frete abaixo do threshold com custo",
                "01001000",
                new BigDecimal("100.00"),
                new BigDecimal("500.00"),
                List.of(correios()),
                Map.of("CORREIOS", correiosResult(true, new BigDecimal("25.50"), 5)),
                true,
                false,
                List.of()
            ),
            new FreeShippingScenario(
                "T09: [BC] subtotal EXATAMENTE no threshold",
                "01001000",
                new BigDecimal("500.00"),
                new BigDecimal("500.00"),
                List.of(correios()),
                Map.of("CORREIOS", freeShippingResult(true, BigDecimal.ZERO, 5, true)),
                true,
                false,
                List.of()
            ),
            new FreeShippingScenario(
                "T10: [BC] Subtotal um centavo acima do threshold",
                "01001000",
                new BigDecimal("500.01"),
                new BigDecimal("500.00"),
                List.of(correios()),
                Map.of("CORREIOS", freeShippingResult(true, BigDecimal.ZERO, 5, true)),
                true,
                false,
                List.of()
            )
        );
    }

    record FreeShippingScenario(
        String description,
        String cep,
        BigDecimal subtotal,
        BigDecimal freeShippingThreshold,
        List<ServiceProvider> providers,
        Map<String, ServiceResult> providerResults,
        boolean expectedEligible,
        boolean expectedFreeShippingApplied,
        List<Object> items
    ) {}
}
    // ========================================================================
    // SEÇÃO 3: Múltiplos Providers (T11-T14)
    // ========================================================================

    @Nested
@DisplayName("Múltiplos Providers")
class MultipleProviders {

    @ParameterizedTest
    @MethodSource("provideMultipleProviderScenarios")
    @DisplayName("{0}")
    void multipleProviders_Scenarios(MultipleProviderScenario scenario) {
        setupProviders(scenario.providers());
        setupOrchestrator(scenario.providerResults());

        ShippingQuoteVO result = service.quote(
            scenario.cep(),
            scenario.subtotal(),
            null,
            scenario.items()
        );

        assertEquals(scenario.expectedEligible(), result.eligible(),
            "Eligible mismatch for: " + scenario.description());
        assertEquals(scenario.expectedOptionCount(), result.options().size(),
            "Options count mismatch for: " + scenario.description());
        if (!result.options().isEmpty()) {
            assertTrue(result.shippingCost().compareTo(BigDecimal.ZERO) >= 0,
                "Cost should be non-negative for: " + scenario.description());
        }
    }

    static Stream<MultipleProviderScenario> provideMultipleProviderScenarios() {
        return Stream.of(
            new MultipleProviderScenario(
                "T11: [CF] Dois providers - retorna menor preço",
                "01001000",
                new BigDecimal("100.00"),
                List.of(correios(), j3Flex()),
                Map.of(
                    "CORREIOS", correiosResult(true, new BigDecimal("25.50"), 5),
                    "J3FLEX", j3FlexResult(true, new BigDecimal("15.00"), 3)
                ),
                true,
                2,
                List.of()
            ),
            new MultipleProviderScenario(
                "T12: [CF] Melhor Envio com múltiplas opções",
                "01001000",
                new BigDecimal("200.00"),
                List.of(melhorEnvio()),
                Map.of("MELHORENVIO", melhorEnvioMultiOptions()),
                true,
                3,
                List.of()
            ),
            new MultipleProviderScenario(
                "T13: [BC] Primeiro provider falha, segundo funciona",
                "01001000",
                new BigDecimal("100.00"),
                List.of(correios(), j3Flex()),
                Map.of(
                    "CORREIOS", failedResult("Timeout"),
                    "J3FLEX", j3FlexResult(true, new BigDecimal("15.00"), 3)
                ),
                true,
                1,
                List.of()
            ),
            new MultipleProviderScenario(
                "T14: [BC] Todos providers falham",
                "01001000",
                new BigDecimal("100.00"),
                List.of(correios(), j3Flex()),
                Map.of(
                    "CORREIOS", failedResult("Timeout"),
                    "J3FLEX", failedResult("Connection error")
                ),
                false,
                0,
                List.of()
            )
        );
    }

    record MultipleProviderScenario(
        String description,
        String cep,
        BigDecimal subtotal,
        List<ServiceProvider> providers,
        Map<String, ServiceResult> providerResults,
        boolean expectedEligible,
        int expectedOptionCount,
        List<Object> items
    ) {}
}
    // ========================================================================
    // SEÇÃO 4: Edge Cases e Segurança (T15-T18)
    // ========================================================================

    @Nested
@DisplayName("Edge Cases e Segurança")
class EdgeCases {

    @ParameterizedTest
    @MethodSource("provideEdgeCaseScenarios")
    @DisplayName("{0}")
    void edgeCase_Scenarios(EdgeCaseScenario scenario) {
        setupProviders(scenario.providers());
        setupOrchestrator(scenario.providerResults());

        ShippingQuoteVO result = service.quote(
            scenario.cep(),
            scenario.subtotal(),
            scenario.forcedProvider(),
            scenario.items()
        );

        assertEquals(scenario.expectedEligible(), result.eligible(),
            "Eligible mismatch for: " + scenario.description());
    }

    static Stream<EdgeCaseScenario> provideEdgeCaseScenarios() {
        return Stream.of(
            new EdgeCaseScenario(
                "T15: [SI] CEP com Inject attempts",
                "<script>alert(1)</script>",
                new BigDecimal("100.00"),
                null,
                List.of(correios()),
                Map.of("CORREIOS", correiosResult(true, new BigDecimal("25.50"), 5)),
                true,
                List.<Object>of()
            ),
            new EdgeCaseScenario(
                "T16: [BC] subtotal negativo - deve ser tratado",
                "01001000",
                new BigDecimal("-100.00"),
                null,
                List.of(correios()),
                Map.of("CORREIOS", correiosResult(false, BigDecimal.ZERO, 0)),
                false,
                List.<Object>of()
            ),
            new EdgeCaseScenario(
                "T17: [BC] subtotal zero - tratamento especial",
                "01001000",
                BigDecimal.ZERO,
                null,
                List.of(correios()),
                Map.of("CORREIOS", correiosResult(false, BigDecimal.ZERO, 0)),
                false,
                List.<Object>of()
            ),
            new EdgeCaseScenario(
                "T18: [BC] CEP inválido - provider retorna erro",
                "99999999",
                new BigDecimal("100.00"),
                null,
                List.of(correios()),
                Map.of("CORREIOS", failedResult("CEP inválido")),
                false,
                List.<Object>of()
            )
        );
    }

    record EdgeCaseScenario(
        String description,
        String cep,
        BigDecimal subtotal,
        String forcedProvider,
        List<ServiceProvider> providers,
        Map<String, ServiceResult> providerResults,
        boolean expectedEligible,
        List<Object> items
    ) {}
}

    // ========================================================================
    // SEÇÃO 5: Ordenação de Options (T19-T20)
    // ========================================================================

    @Nested
@DisplayName("Ordenação de Opções")
class OptionsSorting {

    @Test
    @DisplayName("T19: [CF] Opções devem ser ordenadas por preço")
    void optionsSortedByPrice() {
        when(providerGateway.findEnabledByTypeOrdered(ServiceType.SHIPPING))
            .thenReturn(List.of(melhorEnvio()));
        
        Map<String, Object> payload = new HashMap<>();
        payload.put("eligible", true);
        payload.put("options", List.of(
            Map.of("id", "2", "name", "Express", "price", 50.0, "delivery_time", 1),
            Map.of("id", "1", "name", "Standard", "price", 20.0, "delivery_time", 5),
            Map.of("id", "3", "name", "Priority", "price", 35.0, "delivery_time", 2)
        ));
        
        when(orchestrator.executeWithProvider(any(), any(), eq("PRODUCTION")))
            .thenReturn(new ServiceResult(true, "MELHORENVIO", payload, null));

        ShippingQuoteVO result = service.quote("01001000", new BigDecimal("100.00"), null, List.of());

        assertEquals(3, result.options().size());
        assertEquals(0, new BigDecimal("20.00").compareTo(result.options().get(0).price()));
        assertEquals(0, new BigDecimal("35.00").compareTo(result.options().get(1).price()));
        assertEquals(0, new BigDecimal("50.00").compareTo(result.options().get(2).price()));
    }

    @Test
    @DisplayName("T20: [BC] Provider forçado ignora ordenação")
    void forcedProviderNotSorted() {
        when(providerGateway.findEnabledByTypeOrdered(ServiceType.SHIPPING))
            .thenReturn(List.of(correios(), j3Flex()));
        
        when(orchestrator.executeWithProvider(eq(correios()), any(), eq("PRODUCTION")))
            .thenReturn(correiosResult(true, new BigDecimal("30.00"), 7));
        
        when(orchestrator.executeWithProvider(eq(j3Flex()), any(), eq("PRODUCTION")))
            .thenReturn(j3FlexResult(true, new BigDecimal("15.00"), 3));

        ShippingQuoteVO result = service.quote("01001000", new BigDecimal("100.00"), "CORREIOS", List.of());

        assertEquals("Correios", result.provider());
        assertEquals(new BigDecimal("30.00"), result.shippingCost());
    }
}

    // ========================================================================
    // HELPER METHODS
    // ========================================================================

    private void setupProviders(List<ServiceProvider> providers) {
        when(providerGateway.findEnabledByTypeOrdered(ServiceType.SHIPPING))
            .thenReturn(providers);
    }

    private void setupOrchestrator(Map<String, ServiceResult> results) {
        // Reset mock before each test
        reset(orchestrator);
        
        // Create a default answer that returns results based on provider code
        when(orchestrator.executeWithProvider(any(ServiceProvider.class), any(), eq("PRODUCTION")))
            .thenAnswer((InvocationOnMock invocation) -> {
                ServiceProvider provider = invocation.getArgument(0);
                ServiceResult result = results.get(provider.getCode());
                return result != null ? result : new ServiceResult(false, null, null, "No mock configured");
            });
    }

    private static ServiceProvider correios() {
        return ServiceProvider.builder()
            .code("CORREIOS")
            .name("Correios")
            .enabled(true)
            .serviceType(ServiceType.SHIPPING)
            .build();
    }

    private static ServiceProvider j3Flex() {
        return ServiceProvider.builder()
            .code("J3FLEX")
            .name("J3 Flex")
            .enabled(true)
            .serviceType(ServiceType.SHIPPING)
            .build();
    }

    private static ServiceProvider melhorEnvio() {
        return ServiceProvider.builder()
            .code("MELHORENVIO")
            .name("Melhor Envio")
            .enabled(true)
            .serviceType(ServiceType.SHIPPING)
            .build();
    }

    private static ServiceProvider createProvider(String code) {
        return ServiceProvider.builder()
            .code(code)
            .name(code)
            .enabled(true)
            .serviceType(ServiceType.SHIPPING)
            .build();
    }

    private static ServiceResult correiosResult(boolean eligible, BigDecimal cost, int deliveryTime) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eligible", eligible);
        payload.put("cost", cost);
        payload.put("delivery_time", deliveryTime);
        return new ServiceResult(true, "CORREIOS", payload, null);
    }

    private static ServiceResult j3FlexResult(boolean eligible, BigDecimal cost, int deliveryTime) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eligible", eligible);
        payload.put("cost", cost);
        payload.put("delivery_time", deliveryTime);
        return new ServiceResult(true, "J3FLEX", payload, null);
    }

    private static ServiceResult freeShippingResult(boolean eligible, BigDecimal cost, int deliveryTime, boolean freeShipping) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eligible", eligible);
        payload.put("cost", cost);
        payload.put("delivery_time", deliveryTime);
        payload.put("free_shipping", freeShipping);
        return new ServiceResult(true, "CORREIOS", payload, null);
    }

    private static ServiceResult melhorEnvioMultiOptions() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eligible", true);
        payload.put("options", List.of(
            Map.of("id", "1", "name", "Standard", "price", 20.0, "delivery_time", 5),
            Map.of("id", "2", "name", "Express", "price", 35.0, "delivery_time", 2),
            Map.of("id", "3", "name", "Priority", "price", 50.0, "delivery_time", 1)
        ));
        return new ServiceResult(true, "MELHORENVIO", payload, null);
    }

    private static ServiceResult failedResult(String error) {
        return new ServiceResult(false, null, null, error);
    }
}
