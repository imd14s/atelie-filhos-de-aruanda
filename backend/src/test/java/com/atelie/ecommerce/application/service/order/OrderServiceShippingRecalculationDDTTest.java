package com.atelie.ecommerce.application.service.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.common.validation.SecurityValidator;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;

@ExtendWith(MockitoExtension.class)
class OrderServiceShippingRecalculationDDTTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private ProductVariantRepository variantRepository;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private AuditService auditService;
    @Mock
    private CommunicationService communicationService;
    @Mock
    private InvoiceService invoiceService;
    @Mock
    private ShippingAutomationService shippingAutomationService;
    @Mock
    private PaymentService paymentService;
    @Mock
    private CouponService couponService;
    @Mock
    private ShippingService shippingService;
    @Mock
    private StaffNotificationService staffNotificationService;
    @Mock
    private SecurityValidator securityValidator;

    @InjectMocks
    private OrderService orderService;

    @Mock
    private com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService affiliateCommissionService;
    @Mock
    private com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService affiliateCouponService;
    @Mock
    private com.atelie.ecommerce.application.service.affiliate.AffiliateService affiliateService;

    private UUID productId;
    private UUID variantId;
    private Product product;
    private ProductVariant variant;

    record RecalculationScenario(
            String id,
            String description,
            String shippingServiceId,
            String shippingServiceName,
            String shippingZipCode,
            BigDecimal shippingCostRequest,
            ShippingQuoteVO quoteResponse,
            boolean expectException,
            String expectedServiceId,
            String expectedServiceName,
            BigDecimal expectedCost
    ) {
    }

    static Stream<RecalculationScenario> provideScenarios() {
        return Stream.of(
                new RecalculationScenario(
                        "RC01",
                        "Matching serviceId: uses matched option id/name/cost",
                        "1", "PAC", "01310100",
                        new BigDecimal("25.00"),
                        new ShippingQuoteVO("Correios", true, false, new BigDecimal("15.00"), null,
                                List.of(
                                        new ShippingOptionVO("1", "PAC", new BigDecimal("15.00"), 5, false, null),
                                        new ShippingOptionVO("2", "SEDEX", new BigDecimal("30.00"), 2, false, null)
                                )),
                        false,
                        "1", "PAC", new BigDecimal("15.00")
                ),
                new RecalculationScenario(
                        "RC02",
                        "Non-matching serviceId: fallback to first option",
                        "99", "Unknown", "01310100",
                        new BigDecimal("25.00"),
                        new ShippingQuoteVO("Correios", true, false, new BigDecimal("20.00"), null,
                                List.of(
                                        new ShippingOptionVO("1", "PAC", new BigDecimal("15.00"), 5, false, null),
                                        new ShippingOptionVO("2", "SEDEX", new BigDecimal("30.00"), 2, false, null)
                                )),
                        false,
                        "1", "PAC", new BigDecimal("20.00")
                ),
                new RecalculationScenario(
                        "RC03",
                        "Quote returns empty options: no recalculation, cost stays ZERO",
                        "1", "PAC", "01310100",
                        new BigDecimal("25.00"),
                        new ShippingQuoteVO("Correios", true, false, null, null, List.of()),
                        false,
                        "1", "PAC", BigDecimal.ZERO
                ),
                new RecalculationScenario(
                        "RC04",
                        "Exception in quote: prevents order creation",
                        "1", "PAC", "01310100",
                        new BigDecimal("25.00"),
                        null,
                        true,
                        null, null, null
                ),
                new RecalculationScenario(
                        "RC05",
                        "No shippingZipCode: skips recalculation, cost stays ZERO",
                        "1", "PAC", null,
                        new BigDecimal("25.00"),
                        null,
                        false,
                        "1", "PAC", BigDecimal.ZERO
                ),
                new RecalculationScenario(
                        "RC06",
                        "Blank shippingZipCode: skips recalculation, cost stays ZERO",
                        "1", "PAC", "",
                        new BigDecimal("25.00"),
                        null,
                        false,
                        "1", "PAC", BigDecimal.ZERO
                )
        );
    }

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();

        product = Product.builder().id(productId).title("Product").active(true).price(new BigDecimal("100.00")).build();
        variant = ProductVariant.builder().id(variantId).sku("SKU-1").price(new BigDecimal("90.00")).stock(10).build();

        lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(),
                anyBoolean(), anyBoolean());

        lenient().when(productRepository.findById(any())).thenReturn(Optional.of(product));
        lenient().when(variantRepository.findById(any())).thenReturn(Optional.of(variant));
        lenient().when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @ParameterizedTest(name = "{0} - {1}")
    @MethodSource("provideScenarios")
    @DisplayName("DDT: Shipping recalculation scenarios")
    void shippingRecalculation_DDT(RecalculationScenario scenario) {
        if (scenario.quoteResponse() != null) {
            lenient().when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
                    .thenReturn(scenario.quoteResponse());
        } else if (scenario.expectException()) {
            lenient().when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
                    .thenThrow(new RuntimeException("API indisponivel"));
        }

        var itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 1);
        var request = CreateOrderRequest.create(
                "WEB", "EXT-1", "Client", "client@test.com",
                List.of(itemReq),
                "Rua", "1", null, "Bairro", "Cidade", "ST",
                scenario.shippingZipCode(),
                scenario.shippingCostRequest(),
                scenario.shippingServiceId(),
                scenario.shippingServiceName(),
                null, "PIX", BigDecimal.ZERO, null, null, null, null, null, "1", "1", 1
        );

        if (scenario.expectException()) {
            Exception thrown = assertThrows(RuntimeException.class,
                    () -> orderService.createOrder(request, null));
            assertTrue(thrown.getMessage().contains("recálculo de frete"),
                    "Exception message should mention recalculo: " + thrown.getMessage());
            return;
        }

        Order result = orderService.createOrder(request, null);

        assertNotNull(result);
        assertEquals(scenario.expectedServiceId(), result.getShippingServiceId(),
                "shippingServiceId mismatch for " + scenario.id());
        assertEquals(scenario.expectedServiceName(), result.getShippingServiceName(),
                "shippingServiceName mismatch for " + scenario.id());
        assertEquals(0, scenario.expectedCost().compareTo(result.getShippingCost()),
                "shippingCost mismatch for " + scenario.id() + ": expected " + scenario.expectedCost()
                        + " but got " + result.getShippingCost());
    }
}
