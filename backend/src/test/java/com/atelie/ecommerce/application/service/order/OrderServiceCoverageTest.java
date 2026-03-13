package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.api.common.exception.ForbiddenException;
import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.order.ShippingAutomationService;
import com.atelie.ecommerce.domain.auth.UserRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.api.serviceengine.ServiceResult;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderItem;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OrderService - Cobertura Exaustiva")
class OrderServiceCoverageTest {

    @Mock private OrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private InventoryService inventoryService;
    @Mock private AuditService auditService;
    @Mock private CommunicationService communicationService;
    @Mock private InvoiceService invoiceService;
    @Mock private ShippingAutomationService shippingAutomationService;
    @Mock private PaymentService paymentService;
    @Mock private CouponService couponService;

    private OrderService orderService;

    private UUID productId;
    private UUID variantId;
    private Product product;
    private ProductVariant variant;
    private UUID userId;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();
        userId = UUID.randomUUID();

        product = Product.builder()
                .id(productId)
                .name("Test Product")
                .active(true)
                .price(new BigDecimal("100.00"))
                .build();

        variant = ProductVariant.builder()
                .id(variantId)
                .sku("SKU-123")
                .price(new BigDecimal("90.00"))
                .stockQuantity(10)
                .build();
        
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
            couponService
        );
    }

    @Test
    @DisplayName("processMarketplaceOrder: Deve retornar pedido existente")
    void processMarketplaceOrder_Exists() {
        Order existing = Order.builder().id("1").build();
        when(orderRepository.findByExternalIdAndSource("EXT", "MKT")).thenReturn(Optional.of(existing));
        Order result = orderService.processMarketplaceOrder("MKT", "EXT", "C", "c@e.com", List.of());
        assertEquals(existing, result);
    }

    @Test
    @DisplayName("processMarketplaceOrder: Deve criar novo e buscar primeira variante se não informada")
    void processMarketplaceOrder_FallbackVariant() {
        CreateOrderItemRequest item = new CreateOrderItemRequest(productId, null, 1);
        when(orderRepository.findByExternalIdAndSource(any(), any())).thenReturn(Optional.empty());
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findByProductId(productId)).thenReturn(List.of(variant));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.processMarketplaceOrder("MKT", "EXT", "C", "c@e.com", List.of(item));
        assertEquals(variantId.toString(), result.getItems().get(0).getProductVariantId());
    }

    @Test
    @DisplayName("processMarketplaceOrder: Produto sem variantes")
    void processMarketplaceOrder_NoVariants() {
        CreateOrderItemRequest item = new CreateOrderItemRequest(productId, null, 1);
        when(orderRepository.findByExternalIdAndSource(any(), any())).thenReturn(Optional.empty());
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findByProductId(productId)).thenReturn(Collections.emptyList());
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.processMarketplaceOrder("MKT", "EXT", "C", "c@e.com", List.of(item));
        assertNull(result.getItems().get(0).getProductVariantId());
    }

    @Test
    @DisplayName("createOrder: Sucesso com cupom de valor fixo e UTMs")
    void createOrder_FixedCoupon_UTM() {
        CreateOrderItemRequest item = new CreateOrderItemRequest(productId, variantId, 1);
        CreateOrderRequest req = new CreateOrderRequest(
            "SRC", "EXT", "Name", "email@t.com", List.of(item),
            "Street", "1", "C", "N", "City", "ST", "123",
            BigDecimal.TEN, "Prov", "Pix", BigDecimal.ZERO, "FIXED",
            userId, "utmS", "utmM", "utmC", "doc", 1
        );

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Coupon coupon = Coupon.builder()
            .code("FIXED")
            .type(Coupon.CouponType.FIXED)
            .value(new BigDecimal("15.00"))
            .build();
        
        Map<String, Object> validation = new HashMap<>();
        validation.put("valid", true);
        validation.put("coupon", coupon);
        when(couponService.validate(any(), any(), any(), any())).thenReturn(validation);

        Order result = orderService.createOrder(req);
        assertEquals(new BigDecimal("15.00"), result.getDiscount());
        assertEquals("utmS", result.getUtmSource());
        assertEquals(userId.toString(), result.getUserId());
    }

    @Test
    @DisplayName("createOrder: Produto inativo deve falhar")
    void createOrder_InactiveProduct() {
        product.setActive(false);
        CreateOrderRequest req = new CreateOrderRequest("S","E","N","E", List.of(new CreateOrderItemRequest(productId, null, 1)), 
            null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        assertThrows(IllegalStateException.class, () -> orderService.createOrder(req));
    }

    @Test
    @DisplayName("createOrder: Produto sem variantes deve falhar")
    void createOrder_NoVariants() {
        CreateOrderRequest req = new CreateOrderRequest("S","E","N","E", List.of(new CreateOrderItemRequest(productId, null, 1)), 
            null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null);
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findByProductId(productId)).thenReturn(Collections.emptyList());
        assertThrows(IllegalStateException.class, () -> orderService.createOrder(req));
    }

    @Test
    @DisplayName("approveOrder: Fluxo completo com envio de automação e invoice")
    void approveOrder_FullFlow() {
        Order order = createMockOrder(OrderStatus.PENDING, "C", "c@e.com");
        order.setCouponCode("C1");
        order.setTotalAmount(new BigDecimal("200.00"));
        order.setItems(List.of(OrderItem.builder().productName("P1").build()));
        
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        orderService.approveOrder(UUID.fromString(order.getId()));
        
        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(communicationService).sendAutomation(eq(AutomationType.ORDER_CONFIRM), eq("c@e.com"), anyMap());
        verify(invoiceService).emitInvoiceForOrder(any());
    }

    @Test
    @DisplayName("markAsShipped: Sucesso e falha por status incorreto")
    void markAsShipped_Flow() {
        Order order = createMockOrder(OrderStatus.PAID, "C", "c@e.com");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        orderService.markAsShipped(UUID.fromString(order.getId()));
        assertEquals(OrderStatus.SHIPPED, order.getStatus());
        
        order.setStatus(OrderStatus.PENDING);
        assertThrows(IllegalStateException.class, () -> orderService.markAsShipped(UUID.fromString(order.getId())));
    }

    @Test
    @DisplayName("markAsOutForDelivery: Sucesso e falha")
    void markAsOutForDelivery_Flow() {
        Order order = createMockOrder(OrderStatus.SHIPPED, "C", "c@e.com");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        orderService.markAsOutForDelivery(UUID.fromString(order.getId()));
        assertEquals(OrderStatus.OUT_FOR_DELIVERY, order.getStatus());
        
        order.setStatus(OrderStatus.PAID);
        assertThrows(IllegalStateException.class, () -> orderService.markAsOutForDelivery(UUID.fromString(order.getId())));
    }

    @Test
    @DisplayName("markAsDelivered: Sucesso (Admin e Owner) e Erro de Permissão")
    void markAsDelivered_Security() {
        Order order = createMockOrder(OrderStatus.SHIPPED, "C", "c@e.com");
        order.setUserId("OWNER");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        orderService.markAsDelivered(UUID.fromString(order.getId()), "ANY", true);
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        
        order.setStatus(OrderStatus.SHIPPED);
        orderService.markAsDelivered(UUID.fromString(order.getId()), "OWNER", false);
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        
        assertThrows(ForbiddenException.class, () -> orderService.markAsDelivered(UUID.fromString(order.getId()), "OTHER", false));
    }

    @Test
    @DisplayName("cancelOrder: Erro de Permissão")
    void cancelOrder_Forbidden() {
        Order order = createMockOrder(OrderStatus.PAID, "C", "E");
        order.setUserId("OWNER");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        assertThrows(ForbiddenException.class, () -> 
            orderService.cancelOrder(UUID.fromString(order.getId()), "Reason", "OTHER", false));
    }

    @Test
    @DisplayName("Queries: Paginação, Filtros e Not Found")
    void queries_and_NotFound() {
        Pageable p = PageRequest.of(0, 5);
        when(orderRepository.findAll(p)).thenReturn(Page.empty());
        assertNotNull(orderService.getAllOrders(p));
        
        UUID uId = UUID.randomUUID();
        when(orderRepository.findByUserId(uId.toString())).thenReturn(Collections.emptyList());
        assertNotNull(orderService.getUserOrders(uId, uId.toString(), false));
        
        assertThrows(ForbiddenException.class, () -> orderService.getUserOrders(UUID.randomUUID(), "OTHER", false));
        
        when(orderRepository.findById(anyString())).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> orderService.getOrderById(UUID.randomUUID(), "A", true));
    }

    @Test
    @DisplayName("updatePaymentInfo: Sucesso")
    void updatePaymentInfo_Success() {
        Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        orderService.updatePaymentInfo(UUID.fromString(order.getId()), "PIX-123");
        assertEquals("PIX-123", order.getPaymentIdExternal());
    }

    @Test
    @DisplayName("createOrder: Falha na validação do cupom")
    void createOrder_CouponInvalid() {
        CreateOrderItemRequest item = new CreateOrderItemRequest(productId, variantId, 1);
        CreateOrderRequest req = new CreateOrderRequest("S","E","N","E", List.of(item), null,null,null,null,null,null,null,null,null,null,null,"INVALID",null,null,null,null,null,null);
        
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        
        Map<String, Object> validation = new HashMap<>();
        validation.put("valid", false);
        validation.put("message", "Expira");
        when(couponService.validate(any(), any(), any(), any())).thenReturn(validation);
        
        assertThrows(IllegalArgumentException.class, () -> orderService.createOrder(req));
    }

    @Test
    @DisplayName("processMarketplaceOrder: Produto não encontrado deve falhar")
    void processMarketplaceOrder_ProductNotFound() {
        CreateOrderItemRequest item = new CreateOrderItemRequest(productId, null, 1);
        when(orderRepository.findByExternalIdAndSource(any(), any())).thenReturn(Optional.empty());
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> 
            orderService.processMarketplaceOrder("MKT", "EXT", "C", "c@e.com", List.of(item)));
    }

    @Test
    @DisplayName("cancelOrder: Sucesso para pedido pago (aciona estorno)")
    void cancelOrder_Paid_Success() {
        OrderItem item = OrderItem.builder().productVariantId(variantId.toString()).quantity(2).build();
        Order order = createMockOrder(OrderStatus.PAID, "C", "E");
        order.setUserId("OWNER");
        order.setPaymentIdExternal("P1");
        order.setTotalAmount(new BigDecimal("100.00"));
        order.setItems(new ArrayList<>(List.of(item)));

        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        when(variantRepository.findById(any(UUID.class))).thenReturn(Optional.of(variant));
        when(orderRepository.save(any())).thenReturn(order);
        
        // Mock refund success - use lenient to avoid UnnecessaryStubbing if coverage test runs differently
        ServiceResult refundResult = new ServiceResult(true, "OK", Map.of("refund_id", "REF-123"), null);
        lenient().when(paymentService.refundPayment(any(), any())).thenReturn(refundResult);
        
        orderService.cancelOrder(UUID.fromString(order.getId()), "Reason", "OWNER", false);
        
        assertEquals(OrderStatus.CANCELED, order.getStatus());
        verify(variantRepository, atLeastOnce()).findById(any(UUID.class));
        
        // Use verify to check the saved variant's stock
        verify(variantRepository, atLeastOnce()).save(argThat(v -> v.getStockQuantity() == 12));
    }

    @Test
    @DisplayName("refundOrder: Sucesso")
    void refundOrder_Success() {
        Order order = createMockOrder(OrderStatus.PAID, "C", "E");
        order.setPaymentIdExternal("P1");
        order.setTotalAmount(new BigDecimal("100.00"));
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        ServiceResult result = new ServiceResult(true, "OK", Map.of("refund_id", "REF-123"), null);
        when(paymentService.refundPayment(any(), any())).thenReturn(result);
        when(orderRepository.save(any())).thenReturn(order);
        
        Order saved = orderService.refundOrder(UUID.fromString(order.getId()));
        assertEquals("REF-123", saved.getRefundId());
        assertEquals(OrderStatus.CANCELED, saved.getStatus());
    }

    @Test
    @DisplayName("refundOrder: Falha no pagamento")
    void refundOrder_Failure() {
        Order order = createMockOrder(OrderStatus.PAID, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        ServiceResult result = new ServiceResult(false, "Error", null, null);
        when(paymentService.refundPayment(any(), any())).thenReturn(result);
        
        assertThrows(RuntimeException.class, () -> orderService.refundOrder(UUID.fromString(order.getId())));
    }

    @Test
    @DisplayName("getAllOrders: Sucesso")
    void getAllOrders_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        when(orderRepository.findAll(pageable)).thenReturn(Page.empty());
        
        Page<Order> result = orderService.getAllOrders(pageable);
        assertNotNull(result);
    }

    @Test
    @DisplayName("getUserOrders: Sucesso")
    void getUserOrders_Success() {
        when(orderRepository.findByUserId(userId.toString())).thenReturn(List.of());
        
        List<Order> result = orderService.getUserOrders(userId, userId.toString(), false);
        assertNotNull(result);
    }

    @Test
    @DisplayName("getUserOrders: Acesso negado")
    void getUserOrders_Forbidden() {
        assertThrows(ForbiddenException.class, () -> 
            orderService.getUserOrders(userId, "OTHER", false));
    }

    @Test
    @DisplayName("getOrderById: Sucesso como Admin")
    void getOrderById_Admin_Success() {
        Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        Order result = orderService.getOrderById(UUID.fromString(order.getId()), "ANY", true);
        assertEquals(order.getId(), result.getId());
    }

    @Test
    @DisplayName("getOrderById: Pedido não encontrado")
    void getOrderById_NotFound() {
        when(orderRepository.findById(anyString())).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> 
            orderService.getOrderById(UUID.randomUUID(), "ANY", true));
    }

    @Test
    @DisplayName("updatePaymentInfo: Sucesso")
    void updatePaymentInfo_Success() {
        Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        orderService.updatePaymentInfo(UUID.fromString(order.getId()), "NEW-PAY-ID");
        assertEquals("NEW-PAY-ID", order.getPaymentIdExternal());
        verify(orderRepository).save(order);
    }

    @Test
    @DisplayName("createOrder: Sucesso com cupom")
    void createOrder_Success_WithCoupon() {
        CreateOrderItemRequest itemReq = new CreateOrderItemRequest(productId, variantId, 2);
        CreateOrderRequest request = CreateOrderRequest.builder()
                .userId(userId)
                .source("WEB")
                .items(List.of(itemReq))
                .customerName("Client")
                .customerEmail("c@e.com")
                .couponCode("DESC10")
                .build();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Coupon coupon = Coupon.builder().code("DESC10").type(Coupon.CouponType.FIXED).value(new BigDecimal("10.00")).build();
        when(couponService.validate(any(), any(), any(), any())).thenReturn(Map.of("valid", true, "coupon", coupon));

        Order result = orderService.createOrder(request);
        
        assertNotNull(result);
        assertEquals(new BigDecimal("10.00"), result.getDiscount());
        verify(inventoryService).addMovement(any(), any(), anyInt(), anyString(), anyString());
    }

    @Test
    @DisplayName("createOrder: Estoque insuficiente")
    void createOrder_InsufficientStock() {
        CreateOrderItemRequest itemReq = new CreateOrderItemRequest(productId, variantId, 100);
        CreateOrderRequest request = CreateOrderRequest.builder().items(List.of(itemReq)).build();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request));
    }

    @Test
    @DisplayName("approveOrder: Sucesso")
    void approveOrder_Success() {
        Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
        order.setCouponCode("C1");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

        orderService.approveOrder(UUID.fromString(order.getId()));

        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(couponService).incrementUsage("C1");
        verify(invoiceService).emitInvoiceForOrder(any());
        verify(shippingAutomationService).automateShipping(any());
    }

    @Test
    @DisplayName("markAsShipped: Sucesso")
    void markAsShipped_Success() {
        Order order = createMockOrder(OrderStatus.PAID, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

        orderService.markAsShipped(UUID.fromString(order.getId()));

        assertEquals(OrderStatus.SHIPPED, order.getStatus());
        verify(communicationService).sendAutomation(eq(AutomationType.ORDER_SHIPPED), anyString(), any());
    }

    @Test
    @DisplayName("markAsShipped: Erro se não estiver pago")
    void markAsShipped_NotPaid() {
        Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () -> orderService.markAsShipped(UUID.fromString(order.getId())));
    }

    @Test
    @DisplayName("markAsDelivered: Sucesso")
    void markAsDelivered_Success() {
        Order order = createMockOrder(OrderStatus.OUT_FOR_DELIVERY, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

        orderService.markAsDelivered(UUID.fromString(order.getId()));

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
    }

    private Order createMockOrder(OrderStatus status, String name, String email) {
        return Order.builder()
                .id(UUID.randomUUID().toString())
                .customerName(name)
                .customerEmail(email)
                .status(status)
                .userId(UUID.randomUUID().toString())
                .items(new ArrayList<>())
                .build();
    }
}
