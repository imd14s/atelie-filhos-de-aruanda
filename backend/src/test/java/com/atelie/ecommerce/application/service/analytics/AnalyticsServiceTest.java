package com.atelie.ecommerce.application.service.analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.stream.Stream;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.atelie.ecommerce.api.analytics.dto.CustomerProfileResponse;
import com.atelie.ecommerce.domain.order.repository.OrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import com.atelie.ecommerce.infrastructure.persistence.cart.JpaCartRepository;
import com.atelie.ecommerce.infrastructure.persistence.cart.CartEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductFavoriteRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaProductViewHistoryRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.ProductFavoriteEntity;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderItemRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.JpaOrderRepository;
import com.atelie.ecommerce.infrastructure.persistence.order.OrderEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.JpaProductRepository;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.analytics.repository.JpaAnalyticsEventRepository;

import io.micrometer.core.instrument.MeterRegistry;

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

    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        analyticsService = new AnalyticsService(
                orderRepository,
                productRepository,
                orderItemRepository,
                orderJpaRepository,
                cartRepository,
                viewHistoryRepository,
                userRepository,
                favoriteRepository,
                analyticsEventRepository,
                meterRegistry);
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
            org.junit.jupiter.api.Assertions.assertNull(response);
        }
    }

    static Stream<CustomerProfileScenario> customerProfileScenarios() {
        UUID id1 = UUID.randomUUID();
        return Stream.of(
            new CustomerProfileScenario(true, id1, "John Doe", "john@example.com", "Happy Path"),
            new CustomerProfileScenario(false, null, null, "unknown@example.com", "User Not Found")
        );
    }

    record CustomerProfileScenario(
        boolean userFound,
        UUID userId,
        String name,
        String email,
        String description
    ) {}
}
