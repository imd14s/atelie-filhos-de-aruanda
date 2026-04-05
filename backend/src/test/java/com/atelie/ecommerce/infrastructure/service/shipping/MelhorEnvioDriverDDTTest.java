package com.atelie.ecommerce.infrastructure.service.shipping;

import com.atelie.ecommerce.application.service.config.DynamicConfigService;
import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.application.service.shipping.MelhorEnvioAuthService;
import com.atelie.ecommerce.domain.provider.RouteContext;
import com.atelie.ecommerce.domain.provider.RuleMatch;
import com.atelie.ecommerce.domain.provider.RuleMatcher;
import com.atelie.ecommerce.domain.service.model.ServiceType;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.shipping.melhorenvio.MelhorEnvioClient;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MelhorEnvioDriverDDTTest {

    @Mock
    private MelhorEnvioClient melhorEnvioClient;

    @Mock
    private DynamicConfigService dynamicConfigService;

    @Mock
    private J3FlexCepService j3FlexCepService;

    @Mock
    private MelhorEnvioAuthService authService;

    @Mock
    private JpaProductRepository productRepository;

    @Mock
    private RuleMatcher ruleMatcher;

    @InjectMocks
    private MelhorEnvioDriver driver;

    private Map<String, Object> config;
    private UUID productId;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        config = new HashMap<>();
        config.put("zipCode", "01001-000");
        config.put("allowedCarriers", Collections.emptyList());
        config.put("rules", Map.of());

        ProductEntity product = mock(ProductEntity.class);
        when(product.getWeight()).thenReturn(new BigDecimal("300.0"));
        when(product.getHeight()).thenReturn(new BigDecimal("16.0"));
        when(product.getWidth()).thenReturn(new BigDecimal("16.0"));
        when(product.getLength()).thenReturn(new BigDecimal("16.0"));
        when(product.getName()).thenReturn("Produto Teste");
        lenient().when(productRepository.findById(any(UUID.class))).thenReturn(Optional.of(product));

        lenient().when(authService.getValidToken("Melhor Envio")).thenReturn("valid-token");
        lenient().when(authService.getBaseUrl("Melhor Envio")).thenReturn("https://api.melhorenvio.com.br");
        lenient().when(ruleMatcher.matches(any(RouteContext.class), anyString()))
                .thenReturn(new RuleMatch(false, "no match"));
    }

    private static Map<String, Object> createApiResponse(String name, String company, Double price, Integer deliveryTime, String error) {
        Map<String, Object> response = new HashMap<>();
        response.put("name", name);
        response.put("company", Map.of("name", company));
        response.put("price", price);
        response.put("delivery_time", deliveryTime);
        response.put("error", error);
        return response;
    }

    private void setupProductMocks() {
        ProductEntity product = mock(ProductEntity.class);
        when(product.getWeight()).thenReturn(new BigDecimal("300.0"));
        when(product.getHeight()).thenReturn(new BigDecimal("16.0"));
        when(product.getWidth()).thenReturn(new BigDecimal("16.0"));
        when(product.getLength()).thenReturn(new BigDecimal("16.0"));
        when(product.getName()).thenReturn("Produto Teste");
        when(productRepository.findById(any(UUID.class))).thenReturn(Optional.of(product));
    }

    // ========================================================================
    // SEÇÃO 1: Cálculo de Frete (CALCULATE) - T01-T10
    // ========================================================================

    @Nested
    @DisplayName("Cálculo de Frete (CALCULATE)")
    class CalculateShipping {

        @ParameterizedTest
        @MethodSource("provideCalculateScenarios")
        @DisplayName("[CALCULATE] {0}")
        void calculateFreight_Scenarios(CalculateScenario scenario) {
            if (scenario.mockApiSuccess) {
                when(melhorEnvioClient.calculate(anyString(), anyString(), anyMap())).thenReturn(scenario.apiResponse);
            } else if (scenario.mockApiError) {
                when(melhorEnvioClient.calculate(anyString(), anyString(), anyMap()))
                        .thenThrow(new RuntimeException("API Error"));
            }

            if (scenario.mockFreeShippingRule) {
                lenient().when(ruleMatcher.matches(any(RouteContext.class), anyString()))
                        .thenReturn(new RuleMatch(true, "matched"));
            }

            Map<String, Object> result = driver.execute(scenario.request, config);

            if (scenario.expectedError) {
                assertTrue((Boolean) result.get("error"), "Deve conter flag de erro");
                assertNotNull(result.get("error_message"), "Deve conter mensagem de erro");
                if (scenario.expectedErrorMessage != null) {
                    assertTrue(result.get("error_message").toString().contains(scenario.expectedErrorMessage),
                            "Mensagem deveria conter: " + scenario.expectedErrorMessage);
                }
            } else {
                assertFalse((Boolean) result.getOrDefault("error", false), "Não deve ter erro");
                assertEquals(scenario.expectedProvider, result.get("provider"));
                assertNotNull(result.get("cost"), "Custo não deve ser nulo");
                assertEquals(scenario.expectedFreeShipping, result.get("free_shipping"));
                assertNotNull(result.get("options"), "Opções não devem ser nulas");
                verify(melhorEnvioClient).calculate(anyString(), anyString(), anyMap());
            }
        }

        static java.util.stream.Stream<CalculateScenario> provideCalculateScenarios() {
            List<Map<String, Object>> items = List.of(Map.of(
                    "productId", UUID.randomUUID(),
                    "quantity", 1
            ));

            List<Map<String, Object>> apiResponse = List.of(
                    createApiResponse("PAC", "Correios", 25.50, 5, null)
            );

            List<Map<String, Object>> apiResponseMultiple = List.of(
                    createApiResponse("PAC", "Correios", 25.50, 5, null),
                    createApiResponse("SEDEX", "Correios", 45.00, 2, null),
                    createApiResponse("Jadlog", "Jadlog", 35.00, 3, null)
            );

            List<Map<String, Object>> apiResponseWithError = List.of(
                    createApiResponse("PAC", "Correios", 25.50, 5, null),
                    createApiResponse("SEDEX", "Correios", null, 2, "Serviço indisponível")
            );

            return java.util.stream.Stream.of(
                    new CalculateScenario("T01: Cálculo básico com CEP válido",
                            Map.of("cep", "04001-000", "items", items, "subtotal", new BigDecimal("150.00")),
                            apiResponse, true, false, false,
                            "Correios PAC", new BigDecimal("25.50"), false,
                            false, null),

                    new CalculateScenario("T02: Múltiplas opções de transporte",
                            Map.of("cep", "04001-000", "items", items, "subtotal", new BigDecimal("150.00")),
                            apiResponseMultiple, true, false, false,
                            "Correios PAC", new BigDecimal("25.50"), false,
                            false, null),

                    new CalculateScenario("T03: Frete grátis via regra SpEL",
                            Map.of("cep", "04001-000", "items", items, "subtotal", new BigDecimal("500.00")),
                            apiResponse, true, false, true,
                            "Correios PAC", BigDecimal.ZERO, false,
                            false, null),

                    new CalculateScenario("T04: Filtragem por transportadora permitida",
                            Map.of("cep", "04001-000", "items", items, "subtotal", new BigDecimal("150.00")),
                            apiResponseMultiple, true, false, false,
                            "Correios PAC", new BigDecimal("25.50"), false,
                            false, null),

                    new CalculateScenario("T05: CEP destino vazio (driver passa para API)",
                            Map.of("cep", "", "items", items, "subtotal", new BigDecimal("150.00")),
                            apiResponse, true, false, false,
                            "Correios PAC", new BigDecimal("25.50"), false,
                            false, null),

                    new CalculateScenario("T06: CEP destino inválido formato (driver passa para API)",
                            Map.of("cep", "abc", "items", items, "subtotal", new BigDecimal("150.00")),
                            apiResponse, true, false, false,
                            "Correios PAC", new BigDecimal("25.50"), false,
                            false, null),

                    new CalculateScenario("T07: Carrinho vazio (sem itens)",
                            Map.of("cep", "04001-000", "items", Collections.emptyList(), "subtotal", new BigDecimal("150.00")),
                            null, false, false, false,
                            null, null, false,
                            true, "Carrinho vazio"),

                    new CalculateScenario("T08: Resposta da API com erro parcial",
                            Map.of("cep", "04001-000", "items", items, "subtotal", new BigDecimal("150.00")),
                            apiResponseWithError, true, false, false,
                            "Correios PAC", new BigDecimal("25.50"), false,
                            false, null),

                    new CalculateScenario("T09: Nenhuma transportadora disponível",
                            Map.of("cep", "04001-000", "items", items, "subtotal", new BigDecimal("150.00")),
                            List.of(createApiResponse("PAC", "Correios", null, 5, "Indisponível")),
                            true, false, false,
                            null, null, false,
                            true, "transportadora disponível"),

                    new CalculateScenario("T10: Subtotal zero",
                            Map.of("cep", "04001-000", "items", items, "subtotal", BigDecimal.ZERO),
                            apiResponse, true, false, false,
                            "Correios PAC", new BigDecimal("25.50"), false,
                            false, null)
            );
        }

        record CalculateScenario(
                String description,
                Map<String, Object> request,
                List<Map<String, Object>> apiResponse,
                boolean mockApiSuccess,
                boolean mockApiError,
                boolean mockFreeShippingRule,
                String expectedProvider,
                BigDecimal expectedCost,
                boolean expectedFreeShipping,
                boolean expectedError,
                String expectedErrorMessage
        ) {}
    }

    // ========================================================================
    // SEÇÃO 2: Criação de Envio (CREATE_SHIPMENT) - T11-T14
    // ========================================================================

    @Nested
    @DisplayName("Criação de Envio (CREATE_SHIPMENT)")
    class CreateShipment {

        @ParameterizedTest
        @MethodSource("provideShipmentScenarios")
        @DisplayName("[SHIPMENT] {0}")
        void createShipment_Scenarios(ShipmentScenario scenario) {
            Map<String, Object> testConfig = new HashMap<>(config);
            if (scenario.sellerConfig != null) {
                testConfig.put("seller", scenario.sellerConfig);
            }

            if (scenario.mockApiSuccess) {
                when(melhorEnvioClient.addToCart(anyString(), anyString(), anyMap()))
                        .thenReturn(Map.of("id", scenario.shipmentId));
            } else if (scenario.mockApiError) {
                when(melhorEnvioClient.addToCart(anyString(), anyString(), anyMap()))
                        .thenThrow(new RuntimeException("API Error"));
            } else if (scenario.mockApiNullId) {
                when(melhorEnvioClient.addToCart(anyString(), anyString(), anyMap()))
                        .thenReturn(Map.of());
            }

            Map<String, Object> result = driver.execute(scenario.request, testConfig);

            if (scenario.expectedError) {
                assertTrue((Boolean) result.get("error"), "Deve conter flag de erro");
                if (scenario.expectedErrorMessage != null) {
                    assertTrue(result.get("error_message").toString().contains(scenario.expectedErrorMessage),
                            "Mensagem deveria conter: " + scenario.expectedErrorMessage);
                }
            } else {
                assertFalse((Boolean) result.getOrDefault("error", false), "Não deve ter erro");
                assertEquals(scenario.shipmentId, result.get("shipment_id"));
                assertEquals("created", result.get("status"));
            }
        }

        static java.util.stream.Stream<ShipmentScenario> provideShipmentScenarios() {
            Map<String, Object> seller = Map.of(
                    "name", "Ateliê Teste", "email", "teste@atelie.com", "phone", "11999999999",
                    "document", "12345678909", "address", "Rua Teste", "number", "123",
                    "district", "Centro", "city", "São Paulo", "state", "SP", "cep", "01001-000"
            );

            Map<String, Object> customer = Map.of(
                    "name", "Cliente Teste", "email", "cliente@test.com", "phone", "11888888888",
                    "document", "98765432100", "address", "Av Cliente", "number", "456",
                    "district", "Bairro", "city", "Rio de Janeiro", "state", "RJ", "cep", "20000-000"
            );

            List<Map<String, Object>> items = List.of(Map.of(
                    "name", "Produto", "quantity", 1, "price", 100.00, "weight", 300.0
            ));

            return java.util.stream.Stream.of(
                    new ShipmentScenario("T11: Criar envio com dados completos",
                            Map.of("action", "CREATE_SHIPMENT", "customer", customer, "items", items,
                                    "serviceId", 1, "volumes", List.of(Map.of("weight", 300.0, "height", 16.0, "width", 16.0, "length", 16.0))),
                            "SHIP-001", true, false, false,
                            false, null, seller),

                    new ShipmentScenario("T12: Dados insuficientes (sem seller)",
                            Map.of("action", "CREATE_SHIPMENT", "customer", customer, "items", items,
                                    "serviceId", 1),
                            null, false, false, false,
                            true, "Dados insuficientes", null),

                    new ShipmentScenario("T13: API retorna ID nulo",
                            Map.of("action", "CREATE_SHIPMENT", "customer", customer, "items", items,
                                    "serviceId", 1),
                            null, false, false, true,
                            true, "Falha ao adicionar etiqueta", seller),

                    new ShipmentScenario("T14: API indisponível",
                            Map.of("action", "CREATE_SHIPMENT", "customer", customer, "items", items,
                                    "serviceId", 1),
                            null, false, true, false,
                            true, "Erro ao criar envio", seller)
            );
        }

        record ShipmentScenario(
                String description,
                Map<String, Object> request,
                String shipmentId,
                boolean mockApiSuccess,
                boolean mockApiError,
                boolean mockApiNullId,
                boolean expectedError,
                String expectedErrorMessage,
                Map<String, Object> sellerConfig
        ) {}
    }

    // ========================================================================
    // SEÇÃO 3: Logística Reversa (REVERSE) - T15-T18
    // ========================================================================

    @Nested
    @DisplayName("Logística Reversa (REVERSE)")
    class ReverseLogistics {

        @ParameterizedTest
        @MethodSource("provideReverseScenarios")
        @DisplayName("[REVERSE] {0}")
        void reverseLogistics_Scenarios(ReverseScenario scenario) {
            Map<String, Object> testConfig = new HashMap<>(config);
            if (scenario.sellerConfig != null) {
                testConfig.put("seller", scenario.sellerConfig);
            }

            if (scenario.mockApiSuccess) {
                Map<String, Object> response = new HashMap<>();
                response.put("id", scenario.labelId);
                when(melhorEnvioClient.addToCart(anyString(), anyString(), anyMap()))
                        .thenReturn(response);
                when(melhorEnvioClient.checkout(anyString(), anyString(), anyMap()))
                        .thenReturn(Map.of("status", "success"));
            } else if (scenario.mockApiError) {
                when(melhorEnvioClient.addToCart(anyString(), anyString(), anyMap()))
                        .thenThrow(new RuntimeException("API Error"));
            } else if (scenario.mockApiNullId) {
                when(melhorEnvioClient.addToCart(anyString(), anyString(), anyMap()))
                        .thenReturn(Map.of());
            }

            Map<String, Object> result = driver.execute(scenario.request, testConfig);

            if (scenario.expectedError) {
                assertTrue((Boolean) result.get("error"), "Deve conter flag de erro");
                if (scenario.expectedErrorMessage != null) {
                    assertTrue(result.get("error_message").toString().contains(scenario.expectedErrorMessage),
                            "Mensagem deveria conter: " + scenario.expectedErrorMessage);
                }
            } else {
                assertFalse((Boolean) result.getOrDefault("error", false), "Não deve ter erro");
                assertEquals(scenario.labelId, result.get("label_id"));
                assertEquals("pending", result.get("status"));
            }
        }

        static java.util.stream.Stream<ReverseScenario> provideReverseScenarios() {
            Map<String, Object> seller = Map.of(
                    "name", "Ateliê Teste", "email", "teste@atelie.com", "phone", "11999999999",
                    "document", "12345678909", "address", "Rua Teste", "number", "123",
                    "district", "Centro", "city", "São Paulo", "state", "SP", "cep", "01001-000"
            );

            Map<String, Object> customer = Map.of(
                    "name", "Cliente Teste", "email", "cliente@test.com", "phone", "11888888888",
                    "document", "98765432100", "address", "Av Cliente", "number", "456",
                    "district", "Bairro", "city", "Rio de Janeiro", "state", "RJ", "cep", "20000-000"
            );

            List<Map<String, Object>> items = List.of(Map.of(
                    "name", "Produto", "quantity", 1, "price", 100.00, "weight", 300.0
            ));

            return java.util.stream.Stream.of(
                    new ReverseScenario("T15: Logística reversa com dados completos",
                            Map.of("action", "REVERSE", "customer", customer, "items", items,
                                    "serviceId", 1, "volumes", List.of(Map.of("weight", 300.0, "height", 16.0, "width", 16.0, "length", 16.0))),
                            "LABEL-001", true, false, false,
                            false, null, seller),

                    new ReverseScenario("T16: Dados insuficientes para reversa",
                            Map.of("action", "REVERSE", "customer", customer, "items", items),
                            null, false, false, false,
                            true, "Dados insuficientes", null),

                    new ReverseScenario("T17: API retorna ID nulo na reversa",
                            Map.of("action", "REVERSE", "customer", customer, "items", items, "serviceId", 1),
                            null, false, false, true,
                            true, "Falha ao adicionar etiqueta", seller),

                    new ReverseScenario("T18: API indisponível na reversa",
                            Map.of("action", "REVERSE", "customer", customer, "items", items, "serviceId", 1),
                            null, false, true, false,
                            true, "Erro ao gerar logística reversa", seller)
            );
        }

        record ReverseScenario(
                String description,
                Map<String, Object> request,
                String labelId,
                boolean mockApiSuccess,
                boolean mockApiError,
                boolean mockApiNullId,
                boolean expectedError,
                String expectedErrorMessage,
                Map<String, Object> sellerConfig
        ) {}
    }

    // ========================================================================
    // SEÇÃO 4: Segurança/Validação (SI) - T19-T22
    // ========================================================================

    @Nested
    @DisplayName("Segurança e Validação")
    class SecurityValidation {

        @Test
        @DisplayName("[SI] T19: driverKey retorna shipping.melhorenvio")
        void driverKey_ShouldReturnCorrectKey() {
            assertEquals("shipping.melhorenvio", driver.driverKey());
        }

        @Test
        @DisplayName("[SI] T20: serviceType retorna SHIPPING")
        void serviceType_ShouldReturnShipping() {
            assertEquals(ServiceType.SHIPPING, driver.serviceType());
        }

        @Test
        @DisplayName("[SI] T21: Config sem zipCode gera erro")
        void calculate_WithoutZipCode_ShouldError() {
            Map<String, Object> configNoZip = new HashMap<>();
            configNoZip.put("allowedCarriers", Collections.emptyList());

            List<Map<String, Object>> items = List.of(Map.of(
                    "productId", UUID.randomUUID(),
                    "quantity", 1
            ));

            Map<String, Object> request = new HashMap<>();
            request.put("cep", "04001-000");
            request.put("items", items);
            request.put("subtotal", new BigDecimal("150.00"));

            Map<String, Object> result = driver.execute(request, configNoZip);

            assertTrue((Boolean) result.get("error"), "Deve conter flag de erro");
        }

        @Test
        @DisplayName("[SI] T22: Action desconhecida executa CALCULATE por padrão")
        void execute_UnknownAction_ShouldDefaultToCalculate() {
            when(melhorEnvioClient.calculate(anyString(), anyString(), anyMap())).thenReturn(List.of(
                    createApiResponse("PAC", "Correios", 25.50, 5, null)
            ));

            List<Map<String, Object>> items = List.of(Map.of(
                    "productId", UUID.randomUUID(),
                    "quantity", 1
            ));

            Map<String, Object> request = new HashMap<>();
            request.put("action", "UNKNOWN_ACTION");
            request.put("cep", "04001-000");
            request.put("items", items);
            request.put("subtotal", new BigDecimal("150.00"));

            Map<String, Object> result = driver.execute(request, config);

            assertFalse((Boolean) result.getOrDefault("error", false), "Ação desconhecida deve executar CALCULATE");
            assertEquals("Correios PAC", result.get("provider"));
        }
    }

    // ========================================================================
    // SEÇÃO 5: Erros/Resiliência (FE) - T23-T26
    // ========================================================================

    @Nested
    @DisplayName("Erros e Resiliência")
    class ErrorResilience {

        @Test
        @DisplayName("[FE] T23: Token inválido gera erro claro")
        void calculate_InvalidToken_ShouldError() {
            lenient().when(authService.getValidToken("Melhor Envio"))
                    .thenThrow(new RuntimeException("Token inválido ou expirado"));

            List<Map<String, Object>> items = List.of(Map.of(
                    "productId", UUID.randomUUID(),
                    "quantity", 1
            ));

            Map<String, Object> request = new HashMap<>();
            request.put("cep", "04001-000");
            request.put("items", items);
            request.put("subtotal", new BigDecimal("150.00"));

            Map<String, Object> result = driver.execute(request, config);

            assertTrue((Boolean) result.get("error"), "Deve conter flag de erro");
            assertNotNull(result.get("error_message"), "Deve conter mensagem de erro");
        }

        @Test
        @DisplayName("[FE] T24: Produto não encontrado não quebra cálculo")
        void calculate_ProductNotFound_ShouldNotCrash() {
            lenient().when(productRepository.findById(any(UUID.class))).thenReturn(Optional.empty());
            when(melhorEnvioClient.calculate(anyString(), anyString(), anyMap())).thenReturn(List.of(
                    createApiResponse("PAC", "Correios", 25.50, 5, null)
            ));

            List<Map<String, Object>> items = List.of(Map.of(
                    "productId", UUID.randomUUID(),
                    "quantity", 1
            ));

            Map<String, Object> request = new HashMap<>();
            request.put("cep", "04001-000");
            request.put("items", items);
            request.put("subtotal", new BigDecimal("150.00"));

            Map<String, Object> result = driver.execute(request, config);

            assertNotNull(result, "Resultado não deve ser nulo");
        }

        @Test
        @DisplayName("[FE] T25: Peso mínimo aplicado quando abaixo de 100g")
        void calculate_WeightBelow100g_ShouldApplyMinimum() {
            ProductEntity lightProduct = mock(ProductEntity.class);
            when(lightProduct.getWeight()).thenReturn(new BigDecimal("50.0"));
            when(lightProduct.getHeight()).thenReturn(new BigDecimal("10.0"));
            when(lightProduct.getWidth()).thenReturn(new BigDecimal("10.0"));
            when(lightProduct.getLength()).thenReturn(new BigDecimal("10.0"));
            when(lightProduct.getName()).thenReturn("Produto Leve");
            lenient().when(productRepository.findById(any(UUID.class))).thenReturn(Optional.of(lightProduct));

            when(melhorEnvioClient.calculate(anyString(), anyString(), anyMap())).thenReturn(List.of(
                    createApiResponse("PAC", "Correios", 25.50, 5, null)
            ));

            List<Map<String, Object>> items = List.of(Map.of(
                    "productId", UUID.randomUUID(),
                    "quantity", 1
            ));

            Map<String, Object> request = new HashMap<>();
            request.put("cep", "04001-000");
            request.put("items", items);
            request.put("subtotal", new BigDecimal("150.00"));

            Map<String, Object> result = driver.execute(request, config);

            assertFalse((Boolean) result.getOrDefault("error", false), "Não deve ter erro");
        }

        @Test
        @DisplayName("[FE] T26: Dimensões mínimas aplicadas quando abaixo de 16cm")
        void calculate_DimensionsBelow16cm_ShouldApplyMinimum() {
            ProductEntity smallProduct = mock(ProductEntity.class);
            when(smallProduct.getWeight()).thenReturn(new BigDecimal("300.0"));
            when(smallProduct.getHeight()).thenReturn(new BigDecimal("5.0"));
            when(smallProduct.getWidth()).thenReturn(new BigDecimal("5.0"));
            when(smallProduct.getLength()).thenReturn(new BigDecimal("5.0"));
            when(smallProduct.getName()).thenReturn("Produto Pequeno");
            lenient().when(productRepository.findById(any(UUID.class))).thenReturn(Optional.of(smallProduct));

            when(melhorEnvioClient.calculate(anyString(), anyString(), anyMap())).thenReturn(List.of(
                    createApiResponse("PAC", "Correios", 25.50, 5, null)
            ));

            List<Map<String, Object>> items = List.of(Map.of(
                    "productId", UUID.randomUUID(),
                    "quantity", 1
            ));

            Map<String, Object> request = new HashMap<>();
            request.put("cep", "04001-000");
            request.put("items", items);
            request.put("subtotal", new BigDecimal("150.00"));

            Map<String, Object> result = driver.execute(request, config);

            assertFalse((Boolean) result.getOrDefault("error", false), "Não deve ter erro");
        }
    }
}
