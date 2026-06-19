package com.atelie.ecommerce.infrastructure.service.shipping;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.application.dto.shipping.ShippingQuoteRequest.ShippingItem;
import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

/**
 * DDT: valida os limites de peso, dimensoes padrao (42x32x42),
 * dimensoes estendidas (13x103x13) e rejeicao por dados incompletos do J3Flex.
 * 
 * IMPORTANTE: Usa ShippingItem DTO (não Map) para espelhar o comportamento real.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: J3FlexDriver - Limites de Peso e Dimensao")
class J3FlexDriverLimitsDDTTest {

    private static final String ELIGIBLE_CEP = "12345678";
    private static final UUID FIRST_PRODUCT = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private J3FlexCepService cepService;

    @Mock
    private JpaProductRepository productRepository;

    private J3FlexDriver driver;

    @BeforeEach
    void setUp() {
        driver = new J3FlexDriver(cepService, productRepository);
        lenient().when(cepService.isEligible(ELIGIBLE_CEP)).thenReturn(true);
    }

    private ProductEntity mockProduct(Double weightGrams, Double widthCm, Double heightCm, Double lengthCm, String title) {
        ProductEntity product = mock(ProductEntity.class);
        lenient().when(product.getWeight()).thenReturn(weightGrams != null ? BigDecimal.valueOf(weightGrams) : null);
        lenient().when(product.getWidth()).thenReturn(widthCm != null ? BigDecimal.valueOf(widthCm) : null);
        lenient().when(product.getHeight()).thenReturn(heightCm != null ? BigDecimal.valueOf(heightCm) : null);
        lenient().when(product.getLength()).thenReturn(lengthCm != null ? BigDecimal.valueOf(lengthCm) : null);
        lenient().when(product.getTitle()).thenReturn(title);
        return product;
    }

    private List<Object> requestWithDTOs(String cep, ShippingItem... items) {
        List<Object> itemsList = new ArrayList<>();
        for (ShippingItem item : items) {
            itemsList.add(item);
        }
        return itemsList;
    }

    private ShippingItem dtoItem(UUID productId, int quantity) {
        ShippingItem item = new ShippingItem();
        item.setProductId(productId);
        item.setQuantity(quantity);
        return item;
    }

    // =========================================================================
    // LIMITE DE PESO (15kg) - Testa com DTO real
    // =========================================================================

    @ParameterizedTest(name = "{index} => {3}")
    @MethodSource("weightLimitCases")
    @DisplayName("Limite de peso: valida fronteira de 15kg (compareTo > 0)")
    void weightLimit(double weightGrams, int quantity, boolean expectedEligible, String description) {
        ProductEntity product = mockProduct(weightGrams, 10.0, 10.0, 10.0, "Produto Peso");
        lenient().when(productRepository.findById(FIRST_PRODUCT)).thenReturn(Optional.of(product));

        List<Object> items = requestWithDTOs(ELIGIBLE_CEP, dtoItem(FIRST_PRODUCT, quantity));
        Map<String, Object> request = Map.of("cep", ELIGIBLE_CEP, "items", items);

        Map<String, Object> response = driver.execute(request, Map.of("cost", "15.00"));

        assertEquals(expectedEligible, response.get("eligible"),
                "Peso: " + description);
    }

    static Stream<Arguments> weightLimitCases() {
        return Stream.of(
                Arguments.of(7000.0, 2, true, "14kg total, abaixo do limite -> aceito"),
                Arguments.of(7500.0, 2, true, "15kg exato, limite aceito (compareTo > 0)"),
                Arguments.of(7600.0, 2, false, "15.2kg total, excede limite -> rejeitado"),
                Arguments.of(15001.0, 1, false, "15.001kg, excede limite -> rejeitado"));
    }

    // =========================================================================
    // LIMITE DE DIMENSAO PADRAO (42x32x42) - Testa com DTO real
    // =========================================================================

    @ParameterizedTest(name = "{index} => {4}")
    @MethodSource("standardDimensionCases")
    @DisplayName("Limite padrao 42x32x42: valida fronteiras")
    void standardDimensionLimit(double widthCm, double heightCm, double lengthCm,
            boolean expectedEligible, String description) {
        ProductEntity product = mockProduct(500.0, widthCm, heightCm, lengthCm, "Produto Dim");
        lenient().when(productRepository.findById(FIRST_PRODUCT)).thenReturn(Optional.of(product));

        List<Object> items = requestWithDTOs(ELIGIBLE_CEP, dtoItem(FIRST_PRODUCT, 1));
        Map<String, Object> request = Map.of("cep", ELIGIBLE_CEP, "items", items);

        Map<String, Object> response = driver.execute(request, Map.of("cost", "15.00"));

        assertEquals(expectedEligible, response.get("eligible"),
                "Dimensoes: " + description);
    }

    static Stream<Arguments> standardDimensionCases() {
        return Stream.of(
                Arguments.of(39.0, 29.0, 39.0, true, "39x29x39 -> box 42x32x42, dentro do padrao"),
                Arguments.of(40.0, 29.0, 39.0, false, "40x29x39 -> box 43x32x42, excede largura padrao"));
    }

    // =========================================================================
    // LIMITE DE DIMENSAO ESTENDIDA (13x103x13) - Testa com DTO real
    // =========================================================================

    @ParameterizedTest(name = "{index} => {4}")
    @MethodSource("extendedDimensionCases")
    @DisplayName("Limite estendido 13x103x13: valida fronteiras")
    void extendedDimensionLimit(double widthCm, double heightCm, double lengthCm,
            boolean expectedEligible, String description) {
        ProductEntity product = mockProduct(500.0, widthCm, heightCm, lengthCm, "Produto Alto");
        lenient().when(productRepository.findById(FIRST_PRODUCT)).thenReturn(Optional.of(product));

        List<Object> items = requestWithDTOs(ELIGIBLE_CEP, dtoItem(FIRST_PRODUCT, 1));
        Map<String, Object> request = Map.of("cep", ELIGIBLE_CEP, "items", items);

        Map<String, Object> response = driver.execute(request, Map.of("cost", "15.00"));

        assertEquals(expectedEligible, response.get("eligible"),
                "Estendido: " + description);
    }

    static Stream<Arguments> extendedDimensionCases() {
        return Stream.of(
                Arguments.of(10.0, 100.0, 10.0, true, "10x100x10 -> box 13x103x13, dentro do estendido"),
                Arguments.of(11.0, 100.0, 10.0, false, "11x100x10 -> box 14x103x13, excede largura estendida"),
                Arguments.of(10.0, 101.0, 10.0, false, "10x101x10 -> box 13x104x13, excede altura estendida"));
    }

    // =========================================================================
    // REJEICAO POR DADOS INCOMPLETOS - Testa com DTO real
    // =========================================================================

    @ParameterizedTest(name = "{index} => {4}")
    @MethodSource("missingDimensionCases")
    @DisplayName("Produto sem dimensao completa -> rejeitado")
    void rejectMissingDimensions(Double widthCm, Double heightCm, Double lengthCm,
            boolean expectedEligible, String description) {
        ProductEntity product = mockProduct(500.0, widthCm, heightCm, lengthCm, "Produto Incompleto");
        lenient().when(productRepository.findById(FIRST_PRODUCT)).thenReturn(Optional.of(product));

        List<Object> items = requestWithDTOs(ELIGIBLE_CEP, dtoItem(FIRST_PRODUCT, 1));
        Map<String, Object> request = Map.of("cep", ELIGIBLE_CEP, "items", items);

        Map<String, Object> response = driver.execute(request, Map.of("cost", "15.00"));

        assertEquals(expectedEligible, response.get("eligible"), description);
    }

    static Stream<Arguments> missingDimensionCases() {
        return Stream.of(
                Arguments.of(null, 10.0, 10.0, false, "Width nulo -> rejeitado"),
                Arguments.of(10.0, null, 10.0, false, "Height nulo -> rejeitado"),
                Arguments.of(10.0, 10.0, null, false, "Length nulo -> rejeitado"),
                Arguments.of(null, null, null, false, "Todas dimensoes nulas -> rejeitado"));
    }

    // =========================================================================
    // TESTE DE REGRESSAO: DTO vs Map
    // =========================================================================

    @ParameterizedTest(name = "{index} => {2}")
    @MethodSource("dtoVsMapCases")
    @DisplayName("DTO e Map devem produzir mesmo resultado")
    void dtoVsMapConsistency(boolean useDto, boolean expectedEligible, String description) {
        ProductEntity product = mockProduct(7500.0, 10.0, 10.0, 10.0, "Produto Teste");
        lenient().when(productRepository.findById(FIRST_PRODUCT)).thenReturn(Optional.of(product));

        List<Object> items;
        if (useDto) {
            items = requestWithDTOs(ELIGIBLE_CEP, dtoItem(FIRST_PRODUCT, 2)); // 15kg
        } else {
            items = List.of(Map.of("productId", FIRST_PRODUCT, "quantity", 2));
        }
        Map<String, Object> request = Map.of("cep", ELIGIBLE_CEP, "items", items);

        Map<String, Object> response = driver.execute(request, Map.of("cost", "15.00"));

        assertEquals(expectedEligible, response.get("eligible"),
                description + " (useDto=" + useDto + ")");
    }

    static Stream<Arguments> dtoVsMapCases() {
        return Stream.of(
                Arguments.of(true, true, "DTO 15kg exato -> aceito"),
                Arguments.of(false, true, "Map 15kg exato -> aceito"));
    }
}