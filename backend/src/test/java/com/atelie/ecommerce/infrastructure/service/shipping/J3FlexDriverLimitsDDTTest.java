package com.atelie.ecommerce.infrastructure.service.shipping;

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
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.atelie.ecommerce.application.service.shipping.J3FlexCepService;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

/**
 * DDT: valida os limites de peso, dimensoes padrao (42x32x42),
 * dimensoes estendidas (13x103x13) e rejeicao por dados incompletos do J3Flex.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("DDT: J3FlexDriver - Limites de Peso e Dimensao")
class J3FlexDriverLimitsDDTTest {

    private static final String ELIGIBLE_CEP = "12345678";
    private static final UUID FIRST_PRODUCT = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND_PRODUCT = UUID.fromString("00000000-0000-0000-0000-000000000002");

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

    private ProductEntity mockProduct(double weightGrams, double widthCm, double heightCm, double lengthCm, String title) {
        ProductEntity product = mock(ProductEntity.class);
        lenient().when(product.getWeight()).thenReturn(BigDecimal.valueOf(weightGrams));
        lenient().when(product.getWidth()).thenReturn(BigDecimal.valueOf(widthCm));
        lenient().when(product.getHeight()).thenReturn(BigDecimal.valueOf(heightCm));
        lenient().when(product.getLength()).thenReturn(BigDecimal.valueOf(lengthCm));
        lenient().when(product.getTitle()).thenReturn(title);
        return product;
    }

    private Map<String, Object> request(String cep, List<Map<String, Object>> items) {
        return Map.of("cep", cep, "items", items);
    }

    private Map<String, Object> item(UUID productId, int quantity) {
        return Map.of("productId", productId, "quantity", quantity);
    }

    // =========================================================================
    // LIMITE DE PESO (15kg)
    // =========================================================================

    @ParameterizedTest(name = "{index} => {3}")
    @MethodSource("weightLimitCases")
    @DisplayName("Limite de peso: valida fronteira de 15kg (compareTo > 0)")
    void weightLimit(double weightGrams, int quantity, boolean expectedEligible, String description) {
        ProductEntity product = mockProduct(weightGrams, 10.0, 10.0, 10.0, "Produto Peso");
        lenient().when(productRepository.findById(FIRST_PRODUCT)).thenReturn(Optional.of(product));

        Map<String, Object> response = driver.execute(
                request(ELIGIBLE_CEP, List.of(item(FIRST_PRODUCT, quantity))),
                Map.of("cost", "15.00"));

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
    // LIMITE DE DIMENSAO PADRAO (42x32x42)
    // =========================================================================

    @ParameterizedTest(name = "{index} => {3}")
    @MethodSource("standardDimensionCases")
    @DisplayName("Limite padrao 42x32x42: valida fronteiras")
    void standardDimensionLimit(double widthCm, double heightCm, double lengthCm,
            boolean expectedEligible, String description) {
        ProductEntity product = mockProduct(500.0, widthCm, heightCm, lengthCm, "Produto Dim");
        lenient().when(productRepository.findById(FIRST_PRODUCT)).thenReturn(Optional.of(product));

        Map<String, Object> response = driver.execute(
                request(ELIGIBLE_CEP, List.of(item(FIRST_PRODUCT, 1))),
                Map.of("cost", "15.00"));

        assertEquals(expectedEligible, response.get("eligible"),
                "Dimensoes: " + description);
    }

    static Stream<Arguments> standardDimensionCases() {
        return Stream.of(
                Arguments.of(39.0, 29.0, 39.0, true, "39x29x39 -> box 42x32x42, dentro do padrao"),
                Arguments.of(40.0, 29.0, 39.0, false, "40x29x39 -> box 43x32x42, excede largura padrao"));
    }

    // =========================================================================
    // LIMITE DE DIMENSAO ESTENDIDA (13x103x13)
    // =========================================================================

    @ParameterizedTest(name = "{index} => {3}")
    @MethodSource("extendedDimensionCases")
    @DisplayName("Limite estendido 13x103x13: valida fronteiras")
    void extendedDimensionLimit(double widthCm, double heightCm, double lengthCm,
            boolean expectedEligible, String description) {
        ProductEntity product = mockProduct(500.0, widthCm, heightCm, lengthCm, "Produto Alto");
        lenient().when(productRepository.findById(FIRST_PRODUCT)).thenReturn(Optional.of(product));

        Map<String, Object> response = driver.execute(
                request(ELIGIBLE_CEP, List.of(item(FIRST_PRODUCT, 1))),
                Map.of("cost", "15.00"));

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
    // REJEICAO POR DADOS INCOMPLETOS
    // =========================================================================

    @ParameterizedTest(name = "{index} => {2}")
    @MethodSource("missingDimensionCases")
    @DisplayName("Produto sem dimensao completa -> rejeitado")
    void rejectMissingDimensions(Double widthCm, Double heightCm, Double lengthCm, String description) {
        ProductEntity product = mock(ProductEntity.class);
        lenient().when(product.getWeight()).thenReturn(new BigDecimal("500.0"));
        lenient().when(product.getTitle()).thenReturn("Produto Incompleto");
        if (widthCm != null)
            lenient().when(product.getWidth()).thenReturn(BigDecimal.valueOf(widthCm));
        else
            lenient().when(product.getWidth()).thenReturn(null);
        if (heightCm != null)
            lenient().when(product.getHeight()).thenReturn(BigDecimal.valueOf(heightCm));
        else
            lenient().when(product.getHeight()).thenReturn(null);
        if (lengthCm != null)
            lenient().when(product.getLength()).thenReturn(BigDecimal.valueOf(lengthCm));
        else
            lenient().when(product.getLength()).thenReturn(null);
        lenient().when(productRepository.findById(FIRST_PRODUCT)).thenReturn(Optional.of(product));

        Map<String, Object> response = driver.execute(
                request(ELIGIBLE_CEP, List.of(item(FIRST_PRODUCT, 1))),
                Map.of("cost", "15.00"));

        assertEquals(false, response.get("eligible"), description);
    }

    static Stream<Arguments> missingDimensionCases() {
        return Stream.of(
                Arguments.of(null, 10.0, 10.0, "Width nulo -> rejeitado"),
                Arguments.of(10.0, null, 10.0, "Height nulo -> rejeitado"),
                Arguments.of(10.0, 10.0, null, "Length nulo -> rejeitado"),
                Arguments.of(null, null, null, "Todas dimensoes nulas -> rejeitado"));
    }
}
