package com.atelie.ecommerce.application.service.order;
 
import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.api.shipping.dto.ShippingQuoteResponse;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.api.shipping.service.ShippingService;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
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
 
    @InjectMocks
    private OrderService orderService;
 
    private UUID productId;
    private UUID variantId;
    private Product product;
    private ProductVariant variant;
 
    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();
 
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
        CreateOrderItemRequest itemReq = new CreateOrderItemRequest(productId, variantId, 2);
        CreateOrderRequest request = new CreateOrderRequest(
                "STOREFRONT", UUID.randomUUID().toString(), "João", "joao@test.com",
                List.of(itemReq), "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                new BigDecimal("15.00"), "Correios", null, "pix", BigDecimal.ZERO, null,
                null, null, null, null, "12345678909", null, 1
        );
 
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);
        when(variantRepository.save(any(ProductVariant.class))).thenAnswer(i -> i.getArguments()[0]);
        
        // Mock ShippingService.quote
        when(shippingService.quote(anyString(), any(BigDecimal.class), anyString(), anyList()))
                .thenReturn(ShippingQuoteResponse.builder()
                        .provider("Loggi")
                        .eligible(true)
                        .freeShippingApplied(false)
                        .shippingCost(BigDecimal.TEN)
                        .build());
 
        Order result = orderService.createOrder(request, null);
 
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
        verify(communicationService).sendAutomation(any(), anyString(), anyMap());
    }
}
