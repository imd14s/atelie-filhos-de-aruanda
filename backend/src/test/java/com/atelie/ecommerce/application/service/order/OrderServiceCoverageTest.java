package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.ForbiddenException;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.domain.payment.model.TransactionResult;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.application.service.notification.StaffNotificationService;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.catalog.repository.ProductRepository;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.catalog.model.Product;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.atelie.ecommerce.application.security.UserPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

@ExtendWith(MockitoExtension.class)
class OrderServiceCoverageTest {

    @Mock private OrderRepository orderRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductVariantRepository variantRepository;
    @Mock private InventoryService inventoryService;
    @Mock private PaymentService paymentService;
    @Mock private CommunicationService communicationService;
    @Mock private InvoiceService invoiceService;
    @Mock private CouponService couponService;
    @Mock private ShippingAutomationService shippingAutomationService;
    @Mock private com.atelie.ecommerce.application.service.audit.AuditService auditService;
    @Mock private StaffNotificationService staffNotificationService;
    @Mock private com.atelie.ecommerce.domain.common.validation.SecurityValidator securityValidator;

    @InjectMocks
    private OrderService orderService;

    private UUID userId;
    private UUID productId;
    private UUID variantId;
    private Product product;
    private ProductVariant variant;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();

        lenient().doNothing().when(securityValidator).validateField(anyString(), anyString(), anyBoolean(), anyBoolean(), anyBoolean());

        product = Product.builder().id(productId).build();
        variant = ProductVariant.builder().id(variantId).price(new BigDecimal("100.00")).stockQuantity(10).build();
    }

    @Test
    @DisplayName("refundOrder: Sucesso")
    void refundOrder_Success() {
        Order order = createMockOrder(OrderStatus.PAID, "C", "E");
        order.setTotalAmount(new BigDecimal("100.00"));
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        TransactionResult result = TransactionResult.builder()
                .error(false)
                .status("refunded")
                .rawPayload(Map.of("refund_id", "REF-123"))
                .build();
        when(paymentService.refundPayment(any(), any())).thenReturn(result);
        when(orderRepository.save(any())).thenReturn(order);
        
        Order saved = orderService.refundOrder(UUID.fromString(order.getId()), null);
        assertEquals("REF-123", saved.getRefundId());
        assertEquals(OrderStatus.CANCELED, saved.getStatus());
    }

    @Test
    @DisplayName("refundOrder: Falha no pagamento")
    void refundOrder_Failure() {
        Order order = createMockOrder(OrderStatus.PAID, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        TransactionResult result = TransactionResult.builder()
                .error(true)
                .errorMessage("Error")
                .build();
        when(paymentService.refundPayment(any(), any())).thenReturn(result);
        
        assertThrows(RuntimeException.class, () -> orderService.refundOrder(UUID.fromString(order.getId()), null));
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
        when(orderRepository.findByUserId(eq(userId.toString()), any())).thenReturn(Page.empty());
        
        UserPrincipal principal = UserPrincipal.create(userId.toString(), "User", "u@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
        Page<Order> result = orderService.getUserOrders(userId, Pageable.unpaged(), principal);
        assertNotNull(result);
    }

    @Test
    @DisplayName("getUserOrders: Acesso negado")
    void getUserOrders_Forbidden() {
        UserPrincipal other = UserPrincipal.create(UUID.randomUUID().toString(), "Other", "o@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")), false);
        assertThrows(ForbiddenException.class, () -> 
            orderService.getUserOrders(userId, Pageable.unpaged(), other));
    }

    @Test
    @DisplayName("getOrderById: Sucesso como Admin")
    void getOrderById_Admin_Success() {
        Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        UserPrincipal admin = UserPrincipal.create(UUID.randomUUID().toString(), "Admin", "admin@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);
        Order result = orderService.getOrderById(UUID.fromString(order.getId()), admin);
        assertEquals(order.getId(), result.getId());
    }

    @Test
    @DisplayName("getOrderById: Pedido não encontrado")
    void getOrderById_NotFound() {
        when(orderRepository.findById(anyString())).thenReturn(Optional.empty());
        UserPrincipal admin = UserPrincipal.create(UUID.randomUUID().toString(), "Admin", "admin@test.com", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")), false);
        assertThrows(NotFoundException.class, () -> 
            orderService.getOrderById(UUID.randomUUID(), admin));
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
        CreateOrderRequest.OrderItem itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 2);
        CreateOrderRequest request = new CreateOrderRequest(
                "WEB", "EXT-123", "Client", "c@e.com", List.of(itemReq),
                null, null, null, null, null, null, null, BigDecimal.ZERO, null, null, "PIX", 
                BigDecimal.ZERO, "DESC10", userId, null, null, null, null, null, 1
        );

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(orderRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Coupon coupon = Coupon.builder().code("DESC10").type(Coupon.CouponType.FIXED).value(new BigDecimal("10.00")).build();
        when(couponService.validate(any(), any(), any(), any())).thenReturn(CouponValidationResult.valid(coupon, new BigDecimal("10.00")));

        Order result = orderService.createOrder(request, null);
        
        assertNotNull(result);
        assertEquals(new BigDecimal("10.00"), result.getDiscount());
        verify(inventoryService).addMovement(any(), any(), anyInt(), anyString(), anyString());
    }

    @Test
    @DisplayName("createOrder: Estoque insuficiente")
    void createOrder_InsufficientStock() {
        CreateOrderRequest.OrderItem itemReq = new CreateOrderRequest.OrderItem(productId, variantId, 100);
        CreateOrderRequest request = new CreateOrderRequest(
                "WEB", "EXT-123", "Client", "c@e.com", List.of(itemReq),
                null, null, null, null, null, null, null, BigDecimal.ZERO, null, null, "PIX",
                BigDecimal.ZERO, null, userId, null, null, null, null, null, 1
        );

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request, null));
    }

    @Test
    @DisplayName("approveOrder: Sucesso")
    void approveOrder_Success() {
        Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        orderService.approveOrder(UUID.fromString(order.getId()), null);
        
        assertEquals(OrderStatus.PAID, order.getStatus());
        verify(invoiceService).emitInvoiceForOrder(any(UUID.class));
        verify(shippingAutomationService).automateShipping(eq(order));
    }

    @Test
    @DisplayName("markAsShipped: Sucesso")
    void markAsShipped_Success() {
        Order order = createMockOrder(OrderStatus.PAID, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

        orderService.markAsShipped(UUID.fromString(order.getId()), null);

        assertEquals(OrderStatus.SHIPPED, order.getStatus());
        verify(communicationService).sendAutomation(eq(AutomationType.ORDER_SHIPPED), anyString(), any(com.atelie.ecommerce.domain.marketing.dto.EmailContext.class));
    }

    @Test
    @DisplayName("markAsShipped: Erro se não estiver pago")
    void markAsShipped_NotPaid() {
        Order order = createMockOrder(OrderStatus.PENDING, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));

        assertThrows(IllegalStateException.class, () -> orderService.markAsShipped(UUID.fromString(order.getId()), null));
    }

    @Test
    @DisplayName("markAsDelivered: Sucesso")
    void markAsDelivered_Success() {
        Order order = createMockOrder(OrderStatus.OUT_FOR_DELIVERY, "C", "E");
        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        
        UserPrincipal admin = UserPrincipal.create(
                "admin-123",
                "Admin",
                "admin@test.com",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
                false
        );

        orderService.markAsDelivered(UUID.fromString(order.getId()), admin);

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
    }

    private Order createMockOrder(OrderStatus status, String name, String email) {
        return Order.builder()
                .id(UUID.randomUUID().toString())
                .customerName(name)
                .customerEmail(email)
                .status(status)
                .userId(UUID.randomUUID().toString())
                .paymentIdExternal("PAY-123")
                .items(new ArrayList<>())
                .build();
    }
}
