package com.atelie.ecommerce.application.service.analytics;
 
import com.atelie.ecommerce.domain.order.model.Order;
import com.atelie.ecommerce.domain.order.model.OrderStatus;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductViewHistoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
 
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;

import java.util.Collections;
import java.util.List;
 
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
 
@ExtendWith(MockitoExtension.class)
class AnalyticsServiceNpeReproductionTest {
 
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
    private MeterRegistry meterRegistry;
 
    @InjectMocks
    private AnalyticsService analyticsService;
 
    @Test
    void shouldNotThrowNpeWhenOrderTotalAmountIsNull() {
        // Mocking an order with PAID status but null totalAmount (illegal state but possible in corrupted data)
        Order badOrder = Order.builder()
                .id("1")
                .status(OrderStatus.PAID)
                .totalAmount(null) // CRITICAL POINT
                .createdAt(OffsetDateTime.now())
                .build();
 
        when(orderRepository.findByCreatedAtAfter(any())).thenReturn(List.of(badOrder));
        when(orderItemRepository.findTopSellingProductsRaw(any(), any())).thenReturn(Collections.emptyList());
 
        assertDoesNotThrow(() -> {
            analyticsService.getDashboardMetrics("30d");
        });
    }

    @Test
    void shouldNotThrowNpeWhenOrderCreatedAtIsNullAndStatusIsValid() {
        // This case is unlikely due to query being for "CreatedAtAfter" but good to be safe if order changes state
        Order badOrder = Order.builder()
                .id("1")
                .status(OrderStatus.PAID)
                .totalAmount(BigDecimal.TEN)
                .createdAt(null) // CRITICAL POINT
                .build();

        when(orderRepository.findByCreatedAtAfter(any())).thenReturn(List.of(badOrder));
        when(orderItemRepository.findTopSellingProductsRaw(any(), any())).thenReturn(Collections.emptyList());

        assertDoesNotThrow(() -> {
            analyticsService.getDashboardMetrics("30d");
        });
    }
}
