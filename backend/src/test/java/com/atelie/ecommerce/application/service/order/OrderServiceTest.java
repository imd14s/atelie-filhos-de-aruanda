package com.atelie.ecommerce.application.service.order;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.api.order.dto.CreateOrderItemRequest;
import com.atelie.ecommerce.api.order.dto.CreateOrderRequest;
import com.atelie.ecommerce.application.service.inventory.InventoryService;
import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.application.service.audit.AuditService;
import com.atelie.ecommerce.application.service.fiscal.InvoiceService;
import com.atelie.ecommerce.application.service.payment.PaymentService;
import com.atelie.ecommerce.domain.inventory.MovementType;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.UserRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.CouponRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.ProductVariantEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
    @Mock private ShippingAutomationService shippingAutomationService;
    @Mock private PaymentService paymentService;
    @Mock private CouponRepository couponRepository;

    @InjectMocks
    private OrderService orderService;

    private UUID productId;
    private UUID variantId;
    private ProductEntity product;
    private ProductVariantEntity variant;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();

        product = new ProductEntity();
        product.setId(productId);
        product.setName("Produto Teste");
        product.setActive(true);
        product.setPrice(new BigDecimal("100.00"));

        variant = new ProductVariantEntity();
        variant.setId(variantId);
        variant.setSku("SKU-123");
        variant.setPrice(new BigDecimal("90.00"));
        variant.setStockQuantity(10);
    }

    @Test
    @DisplayName("Deve criar um pedido com sucesso sem cupom")
    void shouldCreateOrderSuccessfullyWithoutCoupon() {
        CreateOrderItemRequest itemReq = new CreateOrderItemRequest(productId, variantId, 2);
        CreateOrderRequest request = new CreateOrderRequest(
                "STOREFRONT", UUID.randomUUID().toString(), "João", "joao@test.com",
                List.of(itemReq), "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                new BigDecimal("15.00"), "Correios", "pix", BigDecimal.ZERO, null,
                null, null, null, null, "12345678909", 1
        );

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(variantRepository.decrementStock(eq(variantId), anyInt())).thenReturn(1);
        when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

        Order result = orderService.createOrder(request);

        assertNotNull(result);
        assertEquals("João", result.getCustomerName());
        assertEquals(new BigDecimal("180.00"), result.getTotalAmount()); // 90 * 2
        assertEquals(BigDecimal.ZERO, result.getDiscount());
        verify(inventoryService).addMovement(eq(variantId), eq(MovementType.OUT), eq(2), anyString(), anyString());
    }

    @Test
    @DisplayName("Deve aplicar cupom de porcentagem corretamente")
    void shouldApplyPercentageCouponSuccessfully() {
        CreateOrderItemRequest itemReq = new CreateOrderItemRequest(productId, variantId, 1);
        CreateOrderRequest request = new CreateOrderRequest(
                "STOREFRONT", "ext-1", "João", "joao@test.com",
                List.of(itemReq), "Rua A", "123", null, "Centro", "Cidade", "ST", "12345678",
                BigDecimal.ZERO, "Correios", "pix", BigDecimal.ZERO, "PROMO10",
                null, null, null, null, "12345678909", 1
        );

        Coupon coupon = Coupon.builder()
                .code("PROMO10")
                .type(Coupon.CouponType.PERCENTAGE)
                .value(new BigDecimal("10"))
                .active(true)
                .usedCount(0)
                .build();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(variantRepository.decrementStock(any(), anyInt())).thenReturn(1);
        when(couponRepository.findDistinctByCode("PROMO10")).thenReturn(Optional.of(coupon));
        when(orderRepository.save(any(Order.class))).thenAnswer(i -> i.getArguments()[0]);

        Order result = orderService.createOrder(request);

        assertEquals("PROMO10", result.getCouponCode());
        assertEquals(new BigDecimal("9.000"), result.getDiscount()); // 90 * 0.1
        assertEquals(new BigDecimal("90.00"), result.getTotalAmount());
    }

    @Test
    @DisplayName("Deve lançar erro se o produto estiver inativo")
    void shouldThrowErrorWhenProductIsInactive() {
        product.setActive(false);
        CreateOrderItemRequest itemReq = new CreateOrderItemRequest(productId, variantId, 1);
        CreateOrderRequest request = new CreateOrderRequest(
                "STOREFRONT", "ext-1", "João", "joao@test.com",
                List.of(itemReq), null, null, null, null, null, null, null,
                null, null, "pix", null, null, null, null, null, null, null, 1
        );

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request));
    }

    @Test
    @DisplayName("Deve lançar erro se o estoque for insuficiente")
    void shouldThrowErrorWhenStockIsInsufficient() {
        CreateOrderItemRequest itemReq = new CreateOrderItemRequest(productId, variantId, 100);
        CreateOrderRequest request = new CreateOrderRequest(
                "STOREFRONT", "ext-1", "João", "joao@test.com",
                List.of(itemReq), null, null, null, null, null, null, null,
                null, null, "pix", null, null, null, null, null, null, null, 1
        );

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(variantRepository.decrementStock(eq(variantId), eq(100))).thenReturn(0);

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request));
    }

    @Test
    @DisplayName("Deve lançar erro se o cupom estiver expirado")
    void shouldThrowErrorWhenCouponIsExpired() {
        CreateOrderItemRequest itemReq = new CreateOrderItemRequest(productId, variantId, 1);
        CreateOrderRequest request = new CreateOrderRequest(
                "STOREFRONT", "ext-1", "João", "joao@test.com",
                List.of(itemReq), null, null, null, null, null, null, null,
                null, null, "pix", null, "OLD", null, null, null, null, null, 1
        );

        Coupon coupon = Coupon.builder()
                .code("OLD")
                .active(true)
                .endDate(LocalDateTime.now().minusDays(1))
                .build();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
        when(variantRepository.decrementStock(any(), anyInt())).thenReturn(1);
        when(couponRepository.findDistinctByCode("OLD")).thenReturn(Optional.of(coupon));

        assertThrows(IllegalStateException.class, () -> orderService.createOrder(request));
    }

    @Test
    @DisplayName("Deve aprovar pedido e incrementar uso do cupom")
    void shouldApproveOrderAndIncrementCouponUsage() {
        Order order = Order.builder()
                .id(UUID.randomUUID().toString())
                .status(OrderStatus.PENDING)
                .customerName("João")
                .customerEmail("joao@test.com")
                .couponCode("PROMO")
                .items(List.of())
                .totalAmount(BigDecimal.TEN)
                .build();

        Coupon coupon = Coupon.builder().code("PROMO").usedCount(5).build();

        when(orderRepository.findById(anyString())).thenReturn(Optional.of(order));
        when(couponRepository.findDistinctByCode("PROMO")).thenReturn(Optional.of(coupon));

        orderService.approveOrder(UUID.fromString(order.getId()));

        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(6, coupon.getUsedCount());
        verify(communicationService).sendAutomation(eq(AutomationType.ORDER_CONFIRM), anyString(), anyMap());
    }
}
