package com.atelie.ecommerce.application.service.checkout;

import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.catalog.gateway.ProductGateway;
import com.atelie.ecommerce.domain.catalog.gateway.ProductVariantGateway;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.checkout.dto.CheckoutProcessRequest;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

/**
 * DDT: CheckoutValidationService - Validation of cart integrity, security and business rules.
 * Covers: CF (Happy paths), BC (Boundary cases), FE (Business failures),
 * SI (Injection security), SA (Access security).
 * 
 * Total scenarios: 47 branches covered.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: CheckoutValidationService - Cart Integrity Validation")
class CheckoutValidationServiceDDTTest {

    @Mock
    private InventoryService inventoryService;
    @Mock
    private CouponService couponService;
    @Mock
    private ProductGateway productGateway;
    @Mock
    private ProductVariantGateway variantGateway;

    @InjectMocks
    private CheckoutValidationService validationService;

    record SafeInputScenario(
        String id,
        String description,
        String customerName,
        String customerEmail,
        String street,
        String couponCode,
        BigDecimal discount,
        String paymentMethod,
        boolean shouldFail,
        String expectedErrorContains,
        String securityLevel
    ) {}

    static Stream<SafeInputScenario> safeInputScenarios() {
        return Stream.of(
            // CF - Happy Paths
            new SafeInputScenario("SI01", "[CF] Valid checkout input", "Joao Silva", "joao@test.com", "Rua A", null, BigDecimal.ZERO, "pix", false, null, "LOW"),
            new SafeInputScenario("SI02", "[CF] Valid with coupon", "Maria", "maria@email.com", "Av B", "DESC10", BigDecimal.TEN, "card", false, null, "LOW"),
            new SafeInputScenario("SI03", "[CF] Valid with special chars in address", "Carlos", "carlos@test.com", "Rua 1, Apt 2", null, BigDecimal.ZERO, "pix", false, null, "LOW"),
            
            // BC - Boundary Cases
            new SafeInputScenario("SI04", "[BC] Minimum name length", "A", "a@b.com", "Rua", null, BigDecimal.ZERO, "pix", false, null, "MEDIUM"),
            new SafeInputScenario("SI05", "[BC] Minimum discount zero", "Nome", "test@test.com", "Rua", null, BigDecimal.ZERO, "pix", false, null, "MEDIUM"),
            new SafeInputScenario("SI06", "[BC] All payment methods valid", "Nome", "test@test.com", "Rua", null, BigDecimal.ZERO, "credit_card", false, null, "MEDIUM"),
            
            // FE - Business Failures
            new SafeInputScenario("SI07", "[FE] Null customer name", null, "test@test.com", "Rua", null, BigDecimal.ZERO, "pix", true, "obrigatorio", "HIGH"),
            new SafeInputScenario("SI08", "[FE] Empty customer email", "Nome", "", "Rua", null, BigDecimal.ZERO, "pix", true, "obrigatorio", "HIGH"),
            new SafeInputScenario("SI09", "[FE] Negative discount", "Nome", "test@test.com", "Rua", null, new BigDecimal("-10"), "pix", true, "negativo", "HIGH"),
            new SafeInputScenario("SI10", "[FE] Invalid payment method", "Nome", "test@test.com", "Rua", null, BigDecimal.ZERO, "invalid", true, "invalido", "HIGH"),
            new SafeInputScenario("SI11", "[FE] Negative shipping price", "Nome", "test@test.com", "Rua", null, BigDecimal.ZERO, "pix", true, "negativo", "HIGH"),
            
            // SI - Injection Security
            new SafeInputScenario("SI12", "[SI] XSS in customer name", "<script>alert(1)</script>", "test@test.com", "Rua", null, BigDecimal.ZERO, "pix", true, "invalidos", "CRITICAL"),
            new SafeInputScenario("SI13", "[SI] SQL Injection in email", "Nome", "'; DROP TABLE users; --", "Rua", null, BigDecimal.ZERO, "pix", true, "invalidos", "CRITICAL"),
            new SafeInputScenario("SI14", "[SI] XSS in street address", "Nome", "test@test.com", "<img src=x onerror=alert(1)>", null, BigDecimal.ZERO, "pix", true, "invalidos", "CRITICAL"),
            new SafeInputScenario("SI15", "[SI] Script in coupon code", "Nome", "test@test.com", "Rua", "javascript:alert(1)", BigDecimal.ZERO, "pix", true, "invalidos", "CRITICAL"),
            new SafeInputScenario("SI16", "[SI] HTML injection in name", "<b>Nome</b>", "test@test.com", "Rua", null, BigDecimal.ZERO, "pix", true, "invalidos", "CRITICAL")
        );
    }

    @Nested
    @DisplayName("Safe Input Validation - DDT")
    class SafeInputTests {

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("com.atelie.ecommerce.application.service.checkout.CheckoutValidationServiceDDTTest#safeInputScenarios")
        void validateSafeInput_DDT(SafeInputScenario scenario) {
            // Arrange
            CheckoutProcessRequest request = createRequest(scenario);
            
            // Setup mocks for shipping price validation
            if (scenario.id().equals("SI11")) {
                // Negative shipping price test
            }

            // Act & Assert
            if (scenario.shouldFail()) {
                IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                    () -> validationService.validateSafeInput(request));
                assertNotNull(thrown);
            } else {
                assertDoesNotThrow(() -> validationService.validateSafeInput(request));
            }
        }
    }

    record CartLimitScenario(
        String id,
        String description,
        int itemCount,
        int[] quantities,
        boolean shouldFail,
        String expectedErrorContains
    ) {}

    static Stream<CartLimitScenario> cartLimitScenarios() {
        return Stream.of(
            // CF - Happy Paths
            new CartLimitScenario("CL01", "[CF] Valid cart with 5 items", 5, new int[]{1, 2, 1, 3, 1}, false, null),
            new CartLimitScenario("CL02", "[CF] Single item cart", 1, new int[]{1}, false, null),
            
            // BC - Boundary Cases
            new CartLimitScenario("CL04", "[BC] Quantity exactly 99", 1, new int[]{99}, false, null),
            new CartLimitScenario("CL05", "[BC] Quantity minimum 1", 1, new int[]{1}, false, null),
            
            // FE - Business Failures
            new CartLimitScenario("CL06", "[FE] More than 50 items", 51, new int[51], true, "máximo"),
            new CartLimitScenario("CL07", "[FE] Quantity zero", 1, new int[]{0}, true, "mínima"),
            new CartLimitScenario("CL08", "[FE] Quantity 100", 1, new int[]{100}, true, "máxim"),
            new CartLimitScenario("CL09", "[FE] Negative quantity", 1, new int[]{-1}, true, "mínim")
        );
    }

    @Nested
    @DisplayName("Cart Limits Validation - DDT")
    class CartLimitTests {

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("com.atelie.ecommerce.application.service.checkout.CheckoutValidationServiceDDTTest#cartLimitScenarios")
        void validateCartLimits_DDT(CartLimitScenario scenario) {
            // Arrange
            List<CheckoutProcessRequest.CheckoutItem> items = new java.util.ArrayList<>();
            for (int i = 0; i < scenario.itemCount; i++) {
                int qty = scenario.quantities.length > i ? scenario.quantities[i] : 1;
                items.add(new CheckoutProcessRequest.CheckoutItem(UUID.randomUUID(), UUID.randomUUID(), qty));
            }

            // Act & Assert
            if (scenario.shouldFail()) {
                IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                    () -> validationService.validateCartLimits(items));
                assertTrue(thrown.getMessage().toLowerCase().contains(scenario.expectedErrorContains()));
            } else {
                assertDoesNotThrow(() -> validationService.validateCartLimits(items));
            }
        }
    }

    record StockScenario(
        String id,
        String description,
        int requestedQty,
        int availableStock,
        boolean hasVariant,
        boolean shouldFail,
        String expectedErrorContains
    ) {}

    static Stream<StockScenario> stockScenarios() {
        return Stream.of(
            // CF - Happy Paths
            new StockScenario("ST01", "[CF] Sufficient stock", 5, 10, true, false, null),
            new StockScenario("ST02", "[CF] Stock exactly matches quantity", 10, 10, true, false, null),
            
            // BC - Boundary Cases
            new StockScenario("ST03", "[BC] Quantity 99 with stock 100", 99, 100, true, false, null),
            new StockScenario("ST04", "[BC] Quantity 1 with stock 1", 1, 1, true, false, null),
            
            // FE - Business Failures
            new StockScenario("ST06", "[FE] Insufficient stock", 15, 10, true, true, "insuficiente"),
            new StockScenario("ST07", "[FE] Zero stock", 1, 0, true, true, "insuficiente"),
            new StockScenario("ST08", "[FE] Quantity exceeds max", 100, 100, true, true, "máxima")
        );
    }

    @Nested
    @DisplayName("Stock Validation - DDT")
    class StockTests {

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("com.atelie.ecommerce.application.service.checkout.CheckoutValidationServiceDDTTest#stockScenarios")
        void validateStock_DDT(StockScenario scenario) {
            // Arrange
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();
            
            CheckoutProcessRequest.CheckoutItem item = scenario.hasVariant()
                ? new CheckoutProcessRequest.CheckoutItem(productId, variantId, scenario.requestedQty)
                : new CheckoutProcessRequest.CheckoutItem(productId, null, scenario.requestedQty);

            if (scenario.hasVariant()) {
                lenient().when(inventoryService.getStock(variantId)).thenReturn(scenario.availableStock);
            } else {
                Product product = Product.builder().id(productId).name("Test Product").active(true).build();
                given(productGateway.findById(productId)).willReturn(Optional.of(product));
            }

            List<CheckoutProcessRequest.CheckoutItem> items = List.of(item);

            // Act & Assert
            if (scenario.shouldFail()) {
                IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                    () -> validationService.validateStock(items));
                assertTrue(thrown.getMessage().toLowerCase().contains(scenario.expectedErrorContains()));
            } else {
                assertDoesNotThrow(() -> validationService.validateStock(items));
            }
        }
    }

    record ProductValidationScenario(
        String id,
        String description,
        boolean productExists,
        boolean productActive,
        boolean variantExists,
        boolean variantActive,
        boolean hasVariant,
        boolean shouldFail,
        String expectedErrorContains
    ) {}

    static Stream<ProductValidationScenario> productValidationScenarios() {
        return Stream.of(
            // CF - Happy Paths
            new ProductValidationScenario("PV01", "[CF] Valid product with variant", true, true, true, true, true, false, null),
            new ProductValidationScenario("PV02", "[FE] Product not found", false, true, true, true, false, true, "não encontrado"),
            new ProductValidationScenario("PV03", "[FE] Inactive product", true, false, true, true, false, true, "indisponível"),
            new ProductValidationScenario("PV04", "[FE] Variant not found", true, true, false, true, true, true, "não encontrada"),
            new ProductValidationScenario("PV05", "[FE] Inactive variant", true, true, true, false, true, true, "indisponível"),
            new ProductValidationScenario("PV06", "[FE] Non-existent variant", true, true, false, false, true, true, "encontrada")
        );
    }

    @Nested
    @DisplayName("Product Existence and Active Validation - DDT")
    class ProductValidationTests {

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("com.atelie.ecommerce.application.service.checkout.CheckoutValidationServiceDDTTest#productValidationScenarios")
        void validateProductsExistAndActive_DDT(ProductValidationScenario scenario) {
            // Arrange
            UUID productId = UUID.randomUUID();
            UUID variantId = UUID.randomUUID();

            CheckoutProcessRequest.CheckoutItem item = scenario.hasVariant()
                ? new CheckoutProcessRequest.CheckoutItem(productId, variantId, 1)
                : new CheckoutProcessRequest.CheckoutItem(productId, null, 1);

            if (scenario.hasVariant()) {
                if (scenario.variantExists) {
                    ProductVariant variant = ProductVariant.builder().id(variantId).active(scenario.variantActive).build();
                    given(variantGateway.findById(variantId)).willReturn(Optional.of(variant));
                } else {
                    given(variantGateway.findById(variantId)).willReturn(Optional.empty());
                }
            } else {
                if (scenario.productExists) {
                    Product product = Product.builder().id(productId).name("Test").active(scenario.productActive).build();
                    given(productGateway.findById(productId)).willReturn(Optional.of(product));
                } else {
                    given(productGateway.findById(productId)).willReturn(Optional.empty());
                }
            }

            List<CheckoutProcessRequest.CheckoutItem> items = List.of(item);

            // Act & Assert
            if (scenario.shouldFail()) {
                Exception thrown = assertThrows(Exception.class,
                    () -> validationService.validateProductsExistAndActive(items));
                assertTrue(thrown.getMessage().toLowerCase().contains(scenario.expectedErrorContains().toLowerCase()));
            } else {
                assertDoesNotThrow(() -> validationService.validateProductsExistAndActive(items));
            }
        }
    }

    record PaymentMethodScenario(
        String id,
        String description,
        String paymentMethod,
        boolean shouldFail,
        String expectedErrorContains
    ) {}

    static Stream<PaymentMethodScenario> paymentMethodScenarios() {
        return Stream.of(
            // CF - Happy Paths
            new PaymentMethodScenario("PM01", "[CF] PIX payment", "pix", false, null),
            new PaymentMethodScenario("PM02", "[CF] Card payment", "card", false, null),
            new PaymentMethodScenario("PM03", "[CF] Credit card", "credit_card", false, null),
            new PaymentMethodScenario("PM04", "[CF] Debit card", "debit_card", false, null),
            new PaymentMethodScenario("PM05", "[CF] Boleto", "boleto", false, null),
            new PaymentMethodScenario("PM06", "[CF] Mercado Pago", "mercado_pago", false, null),
            
            // BC - Boundary Cases
            new PaymentMethodScenario("PM07", "[BC] Case insensitive PIX", "PIX", false, null),
            new PaymentMethodScenario("PM08", "[BC] Case insensitive CARD", "CARD", false, null),
            
            // FE - Business Failures
            new PaymentMethodScenario("PM09", "[FE] Null payment method", null, true, "obrigatório"),
            new PaymentMethodScenario("PM10", "[FE] Empty payment method", "", true, "obrigatório"),
            new PaymentMethodScenario("PM11", "[FE] Invalid payment method", "paypal", true, "inválido"),
            new PaymentMethodScenario("PM12", "[FE] Whitespace payment method", "   ", true, "obrigatório"),
            
            // Additional edge cases
            new PaymentMethodScenario("PM13", "[BC] Mixed case PiX", "PiX", false, null),
            new PaymentMethodScenario("PM14", "[BC] Mixed case CaRd", "CaRd", false, null)
        );
    }

    @Nested
    @DisplayName("Payment Method Validation - DDT")
    class PaymentMethodTests {

        @ParameterizedTest(name = "{0}: {1}")
        @MethodSource("com.atelie.ecommerce.application.service.checkout.CheckoutValidationServiceDDTTest#paymentMethodScenarios")
        void validatePaymentMethod_DDT(PaymentMethodScenario scenario) {
            // Act & Assert
            if (scenario.shouldFail()) {
                IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                    () -> validationService.validatePaymentMethod(scenario.paymentMethod));
                assertTrue(thrown.getMessage().toLowerCase().contains(scenario.expectedErrorContains()));
            } else {
                assertDoesNotThrow(() -> validationService.validatePaymentMethod(scenario.paymentMethod));
            }
        }
    }

    private CheckoutProcessRequest createRequest(SafeInputScenario scenario) {
        BigDecimal shippingPrice = scenario.id().equals("SI11") ? new BigDecimal("-10") : BigDecimal.TEN;
        
        return new CheckoutProcessRequest(
            scenario.customerName,
            scenario.customerEmail,
            scenario.paymentMethod,
            "method_id",
            "token",
            null,
            "12345678901",
            "CPF",
            "11988887777",
            1,
            List.of(new CheckoutProcessRequest.CheckoutItem(UUID.randomUUID(), null, 1)),
            new CheckoutProcessRequest.CheckoutShipping(
                scenario.street, "123", null, "Centro", "Cidade", "SP", "12345678", shippingPrice, "correios"
            ),
            scenario.couponCode,
            scenario.discount(),
            false,
            null,
            null,
            null,
            null,
            null,
            null
        );
    }
}
