package com.atelie.ecommerce.application.service.order;
 
import com.atelie.ecommerce.application.dto.order.CreateOrderItemRequest;
import com.atelie.ecommerce.domain.shipping.model.ShippingQuoteVO;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.shipping.ShippingService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.marketing.dto.EmailContext;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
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
 
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
 
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
 
    @Mock private OrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private InventoryService inventoryService;
    @Mock private AuditService auditService;
    @Mock private CommunicationService communicationService;
    @Mock private InvoiceService invoiceService;
    @Mock private com.atelie.ecommerce.application.service.order.ShippingAutomationService shippingAutomationService;
    @Mock private PaymentService paymentService;
    @Mock private CouponService couponService;
    @Mock private ShippingService shippingService;
    @Mock private StaffNotificationService staffNotificationService;
    @Mock private com.atelie.ecommerce.domain.common.validation.SecurityValidator securityValidator;
    @Mock private com.atelie.ecommerce.application.service.affiliate.AffiliateCommissionService affiliateCommissionService;
    @Mock private com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository affiliateCouponRepository;
    @Mock private com.atelie.ecommerce.application.service.affiliate.AffiliateService affiliateService;

    private OrderService orderService;
 
    private UUID productId;
    private UUID variantId;
    private Product product;
    private ProductVariant variant;
 
    @BeforeEach
    void setUp() {
        orderService = new OrderService(
            orderRepository,
            userRepository,
            productRepository,
            variantRepository,
            inventoryService,
            auditService,
            communicationService,
            invoiceService,
            shippingAutomationService,
            paymentService,
            couponService,
            staffNotificationService,
            shippingService,
            securityValidator,
            affiliateCommissionService,
            affiliateCouponRepository,
            affiliateService
        );
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();

        lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());

        product = Product.builder()
                .id(productId)
                .name("Produto Teste")
                .active(true)
                .price(new BigDecimal("100.00"))
                .build();
 
        variant = ProductVariant.builder()
                .id(variantId)
                .sku("SKU-123")
                .price(new BigDecimal("90.00"))
                .stockQuantity(10)
                .build();
    }
 
    @Test
    @DisplayName("Deve criar um pedido com sucesso sem cupom")
    void shouldCreateOrderSuccessfullyWithoutCoupon() {
        var itemReq = new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(productId, variantId, 2);
        var domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.create(
                "STOREFRONT", UUID.randomUUID().toString(), "João", "joao@test.com",
                List.of(itemReq), "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                new BigDecimal("15.00"), "PAC", "Correios", "pix", BigDecimal.ZERO, null,
                null, null, null, null, "12345678909", null, 1
        );
  
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
        when(variantRepository.save(any(ProductVariant.class))).thenAnswer(i -> i.getArguments()[0]);
        
        // Mock ShippingService.quote
        when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
                .thenReturn(new ShippingQuoteVO(
                        "Loggi",
                        true,
                        false,
                        BigDecimal.TEN,
                        null,
                        List.of(new com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO(
                                "PAC", "Loggi PAC", BigDecimal.TEN, 3, false, null
                        ))));
  
        Order result = orderService.createOrder(domainRequest, null);
  
        assertNotNull(result);
        assertEquals("João", result.getCustomerName());
        assertEquals(new BigDecimal("180.00"), result.getTotalAmount());
        verify(inventoryService).addMovement(any(), any(), anyInt(), anyString(), anyString());
    }
 
    @Test
    @DisplayName("Deve aprovar pedido")
    void shouldApproveOrderSuccessfully() {
        Order order = Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .customerName("João")
                .customerEmail("joao@test.com")
                .items(List.of())
                .totalAmount(BigDecimal.TEN)
                .build();
 
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
 
        orderService.approveOrder(UUID.fromString(order.getId()), null);
 
        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(communicationService).sendAutomation(any(AutomationType.class), anyString(), any(EmailContext.class));
    }
 
    @ParameterizedTest
    @MethodSource("provideOrderCreationScenarios")
    @DisplayName("DDT: Deve validar a criação de pedidos")
    void createOrder_DDT(int quantity, BigDecimal shippingCost, BigDecimal expectedTotal, boolean shouldSucceed) {
        var itemReq = new com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.OrderItem(productId, variantId, quantity);
        var domainRequest = com.atelie.ecommerce.domain.order.dto.CreateOrderRequest.create(
                "STOREFRONT", UUID.randomUUID().toString(), "João", "joao@test.com",
                List.of(itemReq), "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                shippingCost, "PAC", "Correios", "pix", BigDecimal.ZERO, null,
                null, null, null, null, "12345678909", null, 1
        );

        if (shouldSucceed) {
            when(productRepository.findById(productId)).thenReturn(Optional.of(product));
            when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
            when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
            when(variantRepository.save(any(ProductVariant.class))).thenAnswer(i -> i.getArguments()[0]);
            
            when(shippingService.quote(anyString(), any(BigDecimal.class), nullable(String.class), anyList()))
                    .thenReturn(new ShippingQuoteVO(
                            "Correios",
                            true,
                            false,
                            shippingCost,
                            null,
                            List.of(new com.atelie.ecommerce.domain.shipping.model.ShippingOptionVO(
                                    "PAC", "Correios PAC", shippingCost, 3, false, null
                            ))));

            Order result = orderService.createOrder(domainRequest, null);

            assertNotNull(result);
            assertEquals(expectedTotal, result.getFinalTotal());
        } else {
            // Se quantity <= 0 o serviço deve lançar exceção (negócio)
            assertThrows(Exception.class, () -> orderService.createOrder(domainRequest, null));
        }
    }

    private static java.util.stream.Stream<Arguments> provideOrderCreationScenarios() {
        return java.util.stream.Stream.of(
            // Qtd 1, Preço 90.00 (variante), Frete 15.00, Desc PIX (4.50) -> Total 100.50
            Arguments.of(1, new BigDecimal("15.00"), new BigDecimal("100.50"), true),
            // Qtd 2, Preço 90.00, Frete 0.00, Desc PIX (9.00) -> Total 171.00
            Arguments.of(2, BigDecimal.ZERO, new BigDecimal("171.00"), true),
            // Qtd 0 -> Erro
            Arguments.of(0, BigDecimal.TEN, BigDecimal.ZERO, false)
        );
    }

    @ParameterizedTest
    @MethodSource("provideStatusTransitionScenarios")
    @DisplayName("DDT: Deve validar transições de status do pedido")
    void statusTransitions_DDT(OrderStatus initialStatus, OrderStatus targetStatus, boolean isApproval) {
        Order order = Order.builder()
                .id(UUID.randomUUID().toString())
                .status(initialStatus)
                .customerName("João")
                .items(List.of())
                .totalAmount(BigDecimal.TEN)
                .build();

        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        lenient().when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

        if (isApproval) {
            orderService.approveOrder(UUID.fromString(order.getId()), null);
            assertEquals(targetStatus, order.getStatus());
        } else {
            // Adicionar outros fluxos se necessário
        }
    }

    private static java.util.stream.Stream<Arguments> provideStatusTransitionScenarios() {
        return java.util.stream.Stream.of(
            Arguments.of(OrderStatus.PENDING, OrderStatus.PAID, true)
        );
    }
}
