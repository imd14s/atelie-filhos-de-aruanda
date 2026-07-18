package com.atelie.ecommerce.infrastructure.shipping.melhorenvio.adapter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MelhorEnvioPayloadBuilderDDTTest {

    @Mock
    private JpaProductRepository productRepository;

    private Order order;
    private Map<String, Object> seller;

    @BeforeEach
    void setUp() {
        order = mock(Order.class);
        seller = new java.util.HashMap<>();
        seller.put("name", "Loja Teste");
        seller.put("email", "loja@teste.com");
        seller.put("phone", "11999999999");
        seller.put("document", "12345678909");
        seller.put("address", "Rua Teste");
        seller.put("number", "123");
        seller.put("district", "Centro");
        seller.put("city", "São Paulo");
        seller.put("state", "SP");
        seller.put("cep", "01001-000");
        seller.put("shippingModel", "DCE");
    }

    // ========================================================================
    // SEÇÃO 1: buildVolumes — Volume partitioning (A4)
    // ========================================================================

    record VolumeScenario(String description, int quantity, double weight, double height, double width, double length,
            int expectedVolumeCount, Class<? extends Throwable> expectedException) {
    }

    static Stream<VolumeScenario> provideVolumeScenarios() {
        return Stream.of(
                new VolumeScenario("T01: Item único — 1 volume", 1, 300.0, 16.0, 16.0, 16.0, 1, null),
                new VolumeScenario("T02: Múltiplas unidades — volumes particionados", 3, 300.0, 16.0, 16.0, 16.0, 3,
                        null),
                new VolumeScenario("T03: Cinco unidades — 5 volumes individuais", 5, 500.0, 20.0, 20.0, 20.0, 5, null),
                new VolumeScenario("T04: Peso/dimensões mínimas aplicadas (weight<100g, height<2cm, width<11cm, length<16cm)",
                        1, 50.0, 1.0, 5.0, 10.0, 1, null),
                new VolumeScenario("T05: Sem produtos válidos — exceção", 0, 0, 0, 0, 0, 0,
                        IllegalStateException.class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideVolumeScenarios")
    @DisplayName("[A4] Volume partitioning — buildVolumes")
    void buildVolumes_Partitioning(VolumeScenario scenario) {
        String productId = UUID.randomUUID().toString();
        OrderItem item = mock(OrderItem.class);
        when(item.getProductId()).thenReturn(productId);
        when(item.getQuantity()).thenReturn(scenario.quantity);
        when(order.getItems()).thenReturn(List.of(item));

        if (scenario.weight > 0) {
            ProductEntity product = mock(ProductEntity.class);
            when(product.getWeight()).thenReturn(BigDecimal.valueOf(scenario.weight));
            when(product.getHeight()).thenReturn(BigDecimal.valueOf(scenario.height));
            when(product.getWidth()).thenReturn(BigDecimal.valueOf(scenario.width));
            when(product.getLength()).thenReturn(BigDecimal.valueOf(scenario.length));
            when(productRepository.findById(any(UUID.class))).thenReturn(Optional.of(product));
        } else {
            when(productRepository.findById(any(UUID.class))).thenReturn(Optional.empty());
        }

        if (scenario.expectedException != null) {
            assertThrows(scenario.expectedException,
                    () -> MelhorEnvioPayloadBuilder.buildVolumes(order, productRepository));
            return;
        }

        List<Map<String, Object>> volumes = MelhorEnvioPayloadBuilder.buildVolumes(order, productRepository);

        assertEquals(scenario.expectedVolumeCount, volumes.size());

        double expectedWeight = Math.max(scenario.weight / 1000.0, 0.1);
        double expectedHeight = Math.max(scenario.height, 2);
        double expectedWidth = Math.max(scenario.width, 11);
        double expectedLength = Math.max(scenario.length, 16);

        for (Map<String, Object> volume : volumes) {
            assertEquals(expectedWeight, (Double) volume.get("weight"), 0.001,
                    "Peso deve ser " + expectedWeight + "kg");
            assertEquals(expectedHeight, (Double) volume.get("height"), 0.001);
            assertEquals(expectedWidth, (Double) volume.get("width"), 0.001);
            assertEquals(expectedLength, (Double) volume.get("length"), 0.001);
        }
    }

    // ========================================================================
    // SEÇÃO 2: buildOptions — tags.url null (A5), DCE key (C4), NFE key
    // ========================================================================

    record OptionsScenario(String description, String shippingModel, String dceKey, String invoiceKey,
            BigDecimal insuranceValue, boolean expectDce, boolean expectNfe, boolean expectTagsUrlNull) {
    }

    static Stream<OptionsScenario> provideOptionsScenarios() {
        return Stream.of(
                new OptionsScenario("T10: DCE sem chave — sem dce no payload", "DCE", null, null,
                        BigDecimal.valueOf(100), false, false, true),
                new OptionsScenario("T11: DCE com chave — dce.key presente", "DCE", "DCE-KEY-123", null,
                        BigDecimal.valueOf(100), true, false, true),
                new OptionsScenario("T12: NFE sem chave — sem invoice no payload", "NFE", null, null,
                        BigDecimal.valueOf(100), false, false, true),
                new OptionsScenario("T13: NFE com chave — invoice.key presente", "NFE", null, "NFE-KEY-456",
                        BigDecimal.valueOf(100), false, true, true),
                new OptionsScenario("T14: insurance_value zero", "DCE", null, null, BigDecimal.ZERO, false, false,
                        true));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideOptionsScenarios")
    @DisplayName("[C4/A5] buildOptions — DCE/NFE tags.url")
    void buildOptions_DCE_NFE_Tags(OptionsScenario scenario) {
        seller.put("shippingModel", scenario.shippingModel);
        seller.put("dceKey", scenario.dceKey);
        seller.put("invoiceKey", scenario.invoiceKey);
        when(order.getOrderNumber()).thenReturn("PEDIDO-001");
        when(order.getId()).thenReturn("order-001");

        Map<String, Object> options = MelhorEnvioPayloadBuilder.buildOptions(order, seller,
                scenario.insuranceValue());

        assertEquals(scenario.insuranceValue().doubleValue(), (Double) options.get("insurance_value"), 0.001);
        assertEquals(false, options.get("receipt"));
        assertEquals(false, options.get("own_hand"));

        if (scenario.expectDce) {
            assertTrue(options.containsKey("dce"), "DCE deve estar presente");
            assertEquals(scenario.dceKey, ((Map<String, Object>) options.get("dce")).get("key"));
        } else {
            assertFalse(options.containsKey("dce"), "DCE não deve estar presente");
        }

        if (scenario.expectNfe) {
            assertTrue(options.containsKey("invoice"), "Invoice deve estar presente");
            assertEquals(scenario.invoiceKey, ((Map<String, Object>) options.get("invoice")).get("key"));
        } else {
            assertFalse(options.containsKey("invoice"), "Invoice não deve estar presente");
        }

        assertTrue(options.containsKey("tags"), "Tags deve estar presente");
        List<Map<String, Object>> tags = (List<Map<String, Object>>) options.get("tags");
        assertEquals(1, tags.size());
        assertEquals("PEDIDO-001", tags.get(0).get("tag"));
        if (scenario.expectTagsUrlNull) {
            assertTrue(tags.get(0).containsKey("url"), "Key 'url' deve existir");
            assertNull(tags.get(0).get("url"), "tags.url deve ser null");
        }
    }

    // ========================================================================
    // SEÇÃO 3: buildFrom (sanitização de campos)
    // ========================================================================

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideBuildFromScenarios")
    @DisplayName("buildFrom — campos obrigatórios e opcionais")
    void buildFrom_Fields(BuildFromScenario scenario) {
        Map<String, Object> from = MelhorEnvioPayloadBuilder.buildFrom(scenario.seller, "01001-000");

        assertEquals(scenario.expectedName, from.get("name"));
        assertEquals(scenario.expectedDocument, from.get("document"));
        assertEquals("01001-000", from.get("postal_code"));

        if (scenario.expectCompanyDocument) {
            assertTrue(from.containsKey("company_document"));
        } else {
            assertNull(from.get("company_document"));
        }
    }

    record BuildFromScenario(String description, Map<String, Object> seller, String expectedName,
            String expectedDocument, boolean expectCompanyDocument) {
    }

    static Stream<BuildFromScenario> provideBuildFromScenarios() {
        Map<String, Object> sellerPF = Map.of("name", "Loja PF", "document", "123.456.789-09");
        Map<String, Object> sellerPJ = Map.of("name", "Loja PJ", "document", "12.345.678/0001-90",
                "company_document", "12.345.678/0001-90");
        return Stream.of(
                new BuildFromScenario("T20: Vendedor PF — sem company_document", sellerPF, "Loja PF", "123.456.789-09",
                        false),
                new BuildFromScenario("T21: Vendedor PJ — com company_document", sellerPJ, "Loja PJ",
                        "12.345.678/0001-90", true));
    }
}
