package com.atelie.ecommerce.application.service.analytics;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.api.analytics.dto.AnalyticsEventRequest;
import com.atelie.ecommerce.domain.analytics.model.CustomerProfileResponse;
import com.atelie.ecommerce.domain.analytics.model.DashboardMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.DemographicMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.FunnelMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.PerformanceMetricsResponse;
import com.atelie.ecommerce.domain.analytics.model.ProductPerformanceResponse;
import com.atelie.ecommerce.domain.analytics.model.RetentionMetricsResponse;
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.analytics.entity.AnalyticsEventEntity;
import com.atelie.ecommerce.infrastructure.persistence.analytics.repository.JpaAnalyticsEventRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductViewHistoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.search.Search;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private JpaProductRepository productRepository;
    @Mock
    private JpaOrderItemRepository orderItemRepository;
    @Mock
    private JpaOrderRepository orderJpaRepository;
    @Mock
    private JpaCartRepository cartRepository;
    @Mock
    private JpaProductViewHistoryRepository viewHistoryRepository;
    @Mock
    private JpaUserRepository userRepository;
    @Mock
    private JpaProductFavoriteRepository favoriteRepository;
    @Mock
    private JpaAnalyticsEventRepository analyticsEventRepository;
    @Mock
    private MeterRegistry meterRegistry;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    void recordEvent_ShouldSaveEvent() {
        com.atelie.ecommerce.api.analytics.dto.AnalyticsEventMetadata metadata = 
            new com.atelie.ecommerce.api.analytics.dto.AnalyticsEventMetadata(
                "/test", null, "test-label", BigDecimal.valueOf(1.0), "test-category"
            );

        AnalyticsEventRequest request = new AnalyticsEventRequest(
            "VIEW", productIdRandom(), variantIdRandom(), "session-1",
            "Desktop", "Chrome", "Brazil", "SP", "Sao Paulo", metadata
        );

        when(productRepository.findById(any())).thenReturn(Optional.of(new ProductEntity()));
        when(userRepository.findById(any())).thenReturn(Optional.of(new UserEntity()));

        assertDoesNotThrow(() -> analyticsService.recordEvent(request));
        verify(analyticsEventRepository).save(any(AnalyticsEventEntity.class));
    }

    private UUID productIdRandom() { return UUID.randomUUID(); }
    private UUID variantIdRandom() { return UUID.randomUUID(); }

    @Test
    void getPerformanceMetrics_Success() {
        Counter counter4xx = mock(Counter.class);
        Counter counter5xx = mock(Counter.class);
        Timer timer = mock(Timer.class);
        
        when(counter4xx.count()).thenReturn(10.0);
        when(counter5xx.count()).thenReturn(5.0);
        when(timer.count()).thenReturn(100L);
        when(timer.mean(any())).thenReturn(50.0);

        Search search4xx = mock(Search.class);
        Search search5xx = mock(Search.class);
        Search searchHttp = mock(Search.class);

        when(meterRegistry.find("api.errors.4xx")).thenReturn(search4xx);
        when(search4xx.counter()).thenReturn(counter4xx);
        
        when(meterRegistry.find("api.errors.5xx")).thenReturn(search5xx);
        when(search5xx.counter()).thenReturn(counter5xx);
        
        when(meterRegistry.find("http.server.requests")).thenReturn(searchHttp);
        when(searchHttp.timer()).thenReturn(timer);

        PerformanceMetricsResponse response = analyticsService.getPerformanceMetrics();

        assertNotNull(response);
        assertEquals(100, response.visits());
        assertEquals(15.0, response.bounceRate().doubleValue());
    }

    @Test
    void getDemographicMetrics_Success() {
        when(userRepository.count()).thenReturn(100L);
        
        AnalyticsEventEntity event = new AnalyticsEventEntity();
        event.setDeviceType("Mobile");
        event.setState("SP");
        
        when(analyticsEventRepository.findByCreatedAtAfter(any())).thenReturn(List.of(event));
        when(userRepository.findAll()).thenReturn(Collections.emptyList());

        DemographicMetricsResponse response = analyticsService.getDemographicMetrics();

        assertNotNull(response);
        
        assertEquals(1L, response.devices().stream()
                .filter(m -> "Mobile".equals(m.label()))
                .findFirst().orElseThrow().value());

        assertEquals(1L, response.states().stream()
                .filter(m -> "SP".equals(m.label()))
                .findFirst().orElseThrow().value());
    }

    @Test
    void getDashboardMetrics_Success() {
        when(productRepository.countByActiveTrue()).thenReturn(10L);
        
        Order order = mock(Order.class);
        when(order.getStatus()).thenReturn(OrderStatus.PAID);
        when(order.getTotalAmount()).thenReturn(BigDecimal.TEN);
        when(order.getCreatedAt()).thenReturn(OffsetDateTime.now());
        
        when(orderRepository.findByCreatedAtAfter(any())).thenReturn(List.of(order));
        when(orderItemRepository.findTopSellingProductsRaw(any(), any())).thenReturn(new ArrayList<>());

        DashboardMetricsResponse response = analyticsService.getDashboardMetrics("30d");

        assertNotNull(response);
        assertEquals(10L, response.activeProducts());
        assertEquals(1, response.totalOrders());
    }

    @Test
    void getFunnelMetrics_Success() {
        when(analyticsEventRepository.countByEventTypeAndCreatedAtAfter(eq("VIEW"), any())).thenReturn(100L);
        when(analyticsEventRepository.countByEventTypeAndCreatedAtAfter(eq("CART_ADD"), any())).thenReturn(50L);
        when(orderJpaRepository.countAllOrdersAfter(any())).thenReturn(10L);
        when(orderJpaRepository.countPaidOrdersAfter(any())).thenReturn(5L);

        FunnelMetricsResponse response = analyticsService.getFunnelMetrics("30d");

        assertNotNull(response);
        assertEquals(100, response.productViews());
        assertEquals(5.0, response.conversionRate().doubleValue());
    }

    @Test
    void getRetentionMetrics_Success() {
        when(orderJpaRepository.sumTotalSales()).thenReturn(BigDecimal.valueOf(1000));
        when(orderJpaRepository.countDistinctCustomers()).thenReturn(10L);
        when(orderJpaRepository.countReturningCustomers()).thenReturn(2L);
        when(orderJpaRepository.countByStatusNot(any())).thenReturn(20L);

        RetentionMetricsResponse response = analyticsService.getRetentionMetrics();

        assertNotNull(response);
        assertEquals(20.0, response.retentionRate().doubleValue());
        assertEquals(100.0, response.customerLifetimeValue().doubleValue());
    }

    @Test
    void getProductPerformanceMetrics_Success() {
        ProductEntity product = new ProductEntity();
        UUID productId = UUID.randomUUID();
        product.setId(productId);
        product.setName("Produto Teste");
        product.setPrice(BigDecimal.TEN);
        
        when(productRepository.findAll()).thenReturn(List.of(product));
        
        AnalyticsEventEntity event = new AnalyticsEventEntity();
        event.setEventType("VIEW");
        event.setProduct(product);
        
        when(analyticsEventRepository.findByCreatedAtAfter(any())).thenReturn(List.of(event));

        List<ProductPerformanceResponse> response = analyticsService.getProductPerformanceMetrics("30d");

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(1L, response.get(0).views());
    }

    @ParameterizedTest
    @MethodSource("customerProfileScenarios")
    void shouldHandleCustomerProfileScenarios(CustomerProfileScenario scenario) {
        // Arrange
        if (scenario.userFound()) {
            UserEntity user = new UserEntity();
            user.setId(scenario.userId());
            user.setName(scenario.name());
            user.setEmail(scenario.email());
            user.setCreatedAt(LocalDateTime.now().minusMonths(6));
            when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.of(user));
            
            when(orderJpaRepository.findDistinctByUserIdOrderByCreatedAtDesc(scenario.userId())).thenReturn(Collections.emptyList());
            when(favoriteRepository.findDistinctByUserId(scenario.userId())).thenReturn(Collections.emptyList());
            when(cartRepository.findByUserId(scenario.userId())).thenReturn(Optional.empty());
            when(viewHistoryRepository.findByUserIdOrderByViewedAtDesc(scenario.userId())).thenReturn(Collections.emptyList());
        } else {
            when(userRepository.findByEmail(scenario.email())).thenReturn(Optional.empty());
        }

        // Act
        CustomerProfileResponse response = analyticsService.getCustomerProfile(scenario.email());

        // Assert
        if (scenario.userFound()) {
            assertNotNull(response);
            assertEquals(scenario.name(), response.name());
            assertEquals(scenario.email(), response.email());
            assertNotNull(response.favoritedItems());
            assertNotNull(response.currentCart());
            assertNotNull(response.recentViews());
        } else {
            assertNull(response);
        }
    }

    static Stream<CustomerProfileScenario> customerProfileScenarios() {
        UUID id1 = UUID.randomUUID();
        return Stream.of(
            new CustomerProfileScenario(true, id1, "John Doe", "john@example.com", "Happy Path", null, "LOW"),
            new CustomerProfileScenario(false, null, null, "unknown@example.com", "User Not Found", "NOT_FOUND", "MEDIUM")
        );
    }

    record CustomerProfileScenario(
        boolean userFound,
        UUID userId,
        String name,
        String email,
        String description,
        String expectedErrorType,
        String securityLevel
    ) {}
}
