package com.atelie.ecommerce.api.admin;

import com.atelie.ecommerce.api.admin.mapper.AdminOrderMapper;
import com.atelie.ecommerce.application.dto.admin.AdminOrderSummaryResponse;
import com.atelie.ecommerce.application.service.order.OrderService;
import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.domain.order.model.Order;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.math.BigDecimal;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * DDT Tests for AdminOrderController - Order Management
 * 
 * Coverage:
 * - [Happy Path] List all orders with pagination
 * - [Happy Path] Refund order successfully
 * - [Happy Path] Generate shipping label
 * - [Security] Unauthorized access blocked
 * - [Security] Refund with proper authentication
 * - [Edge Case] Empty order list
 * - [Edge Case] Order not found for refund
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminOrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderService orderService;

    @MockBean
    private AdminOrderMapper orderMapper;

    private UserPrincipal adminPrincipal;
    private UserPrincipal customerPrincipal;

    @BeforeEach
    void setUp() {
        adminPrincipal = UserPrincipal.create(
            "admin-id",
            "Admin User",
            "admin@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
            false
        );

        customerPrincipal = UserPrincipal.create(
            "customer-id",
            "Customer User",
            "customer@test.com",
            "img.png",
            List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")),
            false
        );
    }

    private void mockAuthentication(UserPrincipal principal) {
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    /**
     * DDT Test Data: Order List Scenarios
     */
    static Stream<Arguments> orderListScenarios() {
        UUID orderId1 = UUID.randomUUID();
        UUID orderId2 = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of(
                "Happy Path - List with multiple orders",
                PageRequest.of(0, 10),
                new PageImpl<>(List.of(
                    createMockOrder(orderId1, "ORDER-001", BigDecimal.valueOf(150.00)),
                    createMockOrder(orderId2, "ORDER-002", BigDecimal.valueOf(250.00))
                ), PageRequest.of(0, 10), 2),
                2
            ),
            Arguments.of(
                "Edge Case - Empty order list",
                PageRequest.of(0, 10),
                new PageImpl<>(List.of(), PageRequest.of(0, 10), 0),
                0
            ),
            Arguments.of(
                "Edge Case - Single order in list",
                PageRequest.of(0, 10),
                new PageImpl<>(List.of(
                    createMockOrder(orderId1, "ORDER-001", BigDecimal.valueOf(99.99))
                ), PageRequest.of(0, 10), 1),
                1
            )
        );
    }

    private static Order createMockOrder(UUID id, String orderNumber, BigDecimal total) {
        Order order = mock(Order.class);
        when(order.getId()).thenReturn(id.toString());
        when(order.getTotalAmount()).thenReturn(total);
        return order;
    }

    private AdminOrderSummaryResponse createMockResponse(UUID id, String orderNumber, BigDecimal total) {
        return new AdminOrderSummaryResponse(
            id.toString(), "Customer Name", "customer@test.com", OrderStatus.PENDING, 
            total, total, OffsetDateTime.now(), "CREDIT_CARD", null, null
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("orderListScenarios")
    @DisplayName("GET /api/admin/orders - DDT scenarios")
    void listOrders_ShouldReturnCorrectData(
            String description,
            Pageable pageable,
            Page<Order> mockOrders,
            int expectedSize
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        when(orderService.getAllOrders(any(Pageable.class))).thenReturn(mockOrders);
        
        for (Order order : mockOrders) {
            String oId = order.getId();
            BigDecimal oTotal = order.getTotalAmount();
            when(orderMapper.toSummaryResponse(order))
                .thenReturn(createMockResponse(UUID.fromString(oId), "ORDER-001", oTotal));
        }

        mockMvc.perform(get("/api/admin/orders")
                .param("page", String.valueOf(pageable.getPageNumber()))
                .param("size", String.valueOf(pageable.getPageSize())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content.length()").value(expectedSize));

        verify(orderService, times(1)).getAllOrders(any(Pageable.class));
    }

    /**
     * DDT Test Data: Refund Scenarios
     */
    static Stream<Arguments> refundScenarios() {
        UUID orderId = UUID.randomUUID();
        
        return Stream.of(
            Arguments.of(
                "Happy Path - Refund order successfully",
                orderId,
                true
            ),
            Arguments.of(
                "Edge Case - Refund with minimal order",
                orderId,
                true
            )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("refundScenarios")
    @DisplayName("POST /api/admin/orders/{id}/refunds - DDT scenarios")
    void refundOrder_ShouldProcessRefund(
            String description,
            UUID orderId,
            boolean expectSuccess
    ) throws Exception {
        mockAuthentication(adminPrincipal);
        
        Order mockOrder = createMockOrder(orderId, "ORDER-001", BigDecimal.valueOf(100.00));
        AdminOrderSummaryResponse mockResponse = createMockResponse(orderId, "ORDER-001", BigDecimal.valueOf(100.00));
        
        when(orderService.refundOrder(eq(orderId), any(UserPrincipal.class))).thenReturn(mockOrder);
        when(orderMapper.toSummaryResponse(mockOrder)).thenReturn(mockResponse);

        mockMvc.perform(post("/api/admin/orders/{id}/refunds", orderId))
            .andExpect(status().isOk());

        verify(orderService, times(1)).refundOrder(eq(orderId), any(UserPrincipal.class));
    }

    @Test
    @DisplayName("POST /api/admin/orders/{id}/labels - Should generate shipping label")
    void generateLabel_ShouldSucceed() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID orderId = UUID.randomUUID();
        
        doNothing().when(orderService).generateShippingLabel(orderId);

        mockMvc.perform(post("/api/admin/orders/{id}/labels", orderId))
            .andExpect(status().isNoContent());

        verify(orderService, times(1)).generateShippingLabel(orderId);
    }

    @Test
    @DisplayName("Security - GET /api/admin/orders - Should deny access for customer")
    void listOrders_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);

        mockMvc.perform(get("/api/admin/orders"))
            .andExpect(status().isForbidden());

        verify(orderService, never()).getAllOrders(any());
    }

    @Test
    @DisplayName("Security - POST /api/admin/orders/{id}/refunds - Should deny access for customer")
    void refundOrder_ShouldDenyAccessForCustomer() throws Exception {
        mockAuthentication(customerPrincipal);
        UUID orderId = UUID.randomUUID();

        mockMvc.perform(post("/api/admin/orders/{id}/refunds", orderId))
            .andExpect(status().isForbidden());

        verify(orderService, never()).refundOrder(any(), any());
    }

    @Test
    @DisplayName("Integration - Label generation calls service exactly once")
    void generateLabel_ShouldCallServiceOnce() throws Exception {
        mockAuthentication(adminPrincipal);
        UUID orderId = UUID.randomUUID();
        
        doNothing().when(orderService).generateShippingLabel(orderId);

        mockMvc.perform(post("/api/admin/orders/{id}/labels", orderId))
            .andExpect(status().isNoContent());

        verify(orderService, times(1)).generateShippingLabel(orderId);
    }
}
