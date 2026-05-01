package com.atelie.ecommerce.api.subscription.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;

import com.atelie.ecommerce.application.dto.subscription.UserSubscriptionItemResponse;
import com.atelie.ecommerce.application.dto.subscription.UserSubscriptionResponse;
import com.atelie.ecommerce.domain.subscription.model.Subscription;

class UserSubscriptionMapperDDTTest {

    private final UserSubscriptionMapper mapper = Mappers.getMapper(UserSubscriptionMapper.class);

    @Nested
    @DisplayName("UserSubscriptionMapper - toResponse Tests")
    class ToResponseTests {

        @Test
        void toResponse_NullSubscription_ReturnsNull() {
            UserSubscriptionResponse result = mapper.toResponse(null);
            assertNull(result);
        }

        @Test
        void toResponse_CompleteSubscription_MapsAllFields() {
            UUID subscriptionId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            UUID planId = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();

            Subscription.SubscriptionItem item = Subscription.SubscriptionItem.builder()
                    .productId(UUID.randomUUID())
                    .productName("Product 1")
                    .quantity(2)
                    .unitPrice(new BigDecimal("49.90"))
                    .build();

            Subscription subscription = Subscription.builder()
                    .id(subscriptionId)
                    .userId(userId)
                    .planId(planId)
                    .planName("Premium Plan")
                    .status("ACTIVE")
                    .frequency("MONTHLY")
                    .totalPrice(new BigDecimal("99.80"))
                    .nextBillingAt(now.plusDays(15))
                    .createdAt(now.minusDays(5))
                    .currentPeriodStart(now.minusDays(5))
                    .currentPeriodEnd(now.plusDays(25))
                    .cancelAtPeriodEnd(false)
                    .cancelledAt(null)
                    .paymentStatus("PAID")
                    .mercadoPagoSubscriptionId("mp-sub-123")
                    .shippingAddressId(UUID.randomUUID())
                    .useDynamicAddress(false)
                    .items(List.of(item))
                    .build();

            UserSubscriptionResponse result = mapper.toResponse(subscription);

            assertNotNull(result);
            assertEquals(subscriptionId, result.id());
            assertEquals(planId, result.planId());
            assertEquals("Premium Plan", result.planName());
            assertEquals("ACTIVE", result.status());
            assertEquals("MONTHLY", result.frequency());
            assertEquals(new BigDecimal("99.80"), result.totalPrice());
            assertNotNull(result.nextBillingAt());
            assertNotNull(result.createdAt());
            assertNotNull(result.paymentStatus());
            assertEquals("PAID", result.paymentStatus());
            assertNotNull(result.items());
            assertEquals(1, result.items().size());
        }

        @Test
        void toResponse_SubscriptionWithMultipleItems_MapsAllItems() {
            Subscription subscription = Subscription.builder()
                    .id(UUID.randomUUID())
                    .planId(UUID.randomUUID())
                    .planName("Family Plan")
                    .status("ACTIVE")
                    .totalPrice(new BigDecimal("200.00"))
                    .items(List.of(
                                    Subscription.SubscriptionItem.builder()
                                            .productId(UUID.randomUUID())
                                            .productName("Product A")
                                            .quantity(3)
                                            .unitPrice(new BigDecimal("30.00"))
                                            .build(),
                                    Subscription.SubscriptionItem.builder()
                                            .productId(UUID.randomUUID())
                                            .productName("Product B")
                                            .quantity(2)
                                            .unitPrice(new BigDecimal("50.00"))
                                            .build(),
                                    Subscription.SubscriptionItem.builder()
                                            .productId(UUID.randomUUID())
                                            .productName("Product C")
                                            .quantity(1)
                                            .unitPrice(new BigDecimal("40.00"))
                                            .build()
                    ))
                    .build();

            UserSubscriptionResponse result = mapper.toResponse(subscription);

            assertNotNull(result);
            assertNotNull(result.items());
            assertEquals(3, result.items().size());
            assertEquals("Product A", result.items().get(0).productName());
            assertEquals("Product B", result.items().get(1).productName());
            assertEquals("Product C", result.items().get(2).productName());
        }

        @Test
        void toResponse_NullItems_EmptyList() {
            Subscription subscription = Subscription.builder()
                    .id(UUID.randomUUID())
                    .planId(UUID.randomUUID())
                    .planName("Empty Plan")
                    .status("ACTIVE")
                    .totalPrice(BigDecimal.ZERO)
                    .items(null)
                    .build();

            UserSubscriptionResponse result = mapper.toResponse(subscription);

            assertNotNull(result);
            assertNotNull(result.items());
            assertTrue(result.items().isEmpty());
        }

        @Test
        void toResponse_CancelledSubscription_MapsCancelFields() {
            LocalDateTime now = LocalDateTime.now();

            Subscription subscription = Subscription.builder()
                    .id(UUID.randomUUID())
                    .planId(UUID.randomUUID())
                    .planName("Cancelled Plan")
                    .status("CANCELLED")
                    .cancelAtPeriodEnd(true)
                    .cancelledAt(now.minusDays(1))
                    .build();

            UserSubscriptionResponse result = mapper.toResponse(subscription);

            assertNotNull(result);
            assertEquals("CANCELLED", result.status());
            assertTrue(result.cancelAtPeriodEnd());
            assertNotNull(result.cancelledAt());
        }

        @ParameterizedTest
        @MethodSource("provideSubscriptionScenarios")
        void toResponse_MappingScenarios(String description, Subscription subscription) {
            UserSubscriptionResponse result = mapper.toResponse(subscription);

            if (subscription == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideSubscriptionScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null subscription", null},
                    new Object[]{"T02: [CF] Full subscription", Subscription.builder()
                            .id(UUID.randomUUID())
                            .userId(UUID.randomUUID())
                            .planId(UUID.randomUUID())
                            .planName("Full Plan")
                            .status("ACTIVE")
                            .frequency("WEEKLY")
                            .totalPrice(new BigDecimal("150.00"))
                            .nextBillingAt(LocalDateTime.now().plusDays(7))
                            .createdAt(LocalDateTime.now().minusDays(10))
                            .currentPeriodStart(LocalDateTime.now().minusDays(10))
                            .currentPeriodEnd(LocalDateTime.now().plusDays(4))
                            .cancelAtPeriodEnd(false)
                            .paymentStatus("PAID")
                            .items(List.of(Subscription.SubscriptionItem.builder()
                                    .productId(UUID.randomUUID())
                                    .productName("Item 1")
                                    .quantity(1)
                                    .unitPrice(new BigDecimal("150.00"))
                                    .build()))
                            .build()},
                    new Object[]{"T03: [BC] Minimal subscription", Subscription.builder()
                            .id(UUID.randomUUID())
                            .planId(UUID.randomUUID())
                            .planName("Min")
                            .status("PENDING")
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("UserSubscriptionMapper - toItemResponse Tests")
    class ToItemResponseTests {

        @Test
        void toItemResponse_NullItem_ReturnsNull() {
            UserSubscriptionItemResponse result = mapper.toItemResponse(null);
            assertNull(result);
        }

        @Test
        void toItemResponse_CompleteItem_MapsAllFields() {
            UUID productId = UUID.randomUUID();

            Subscription.SubscriptionItem item = Subscription.SubscriptionItem.builder()
                    .productId(productId)
                    .productName("Test Product")
                    .quantity(3)
                    .unitPrice(new BigDecimal("29.90"))
                    .build();

            UserSubscriptionItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals(productId, result.productId());
            assertEquals("Test Product", result.productName());
            assertEquals(3, result.quantity());
            assertEquals(new BigDecimal("29.90"), result.unitPrice());
        }

        @Test
        void toItemResponse_ItemWithZeroQuantity_MapsZero() {
            Subscription.SubscriptionItem item = Subscription.SubscriptionItem.builder()
                    .productId(UUID.randomUUID())
                    .productName("Zero Quantity Item")
                    .quantity(0)
                    .unitPrice(new BigDecimal("10.00"))
                    .build();

            UserSubscriptionItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertEquals(0, result.quantity());
        }

        @Test
        void toItemResponse_ItemWithNullPrice_MapsNull() {
            Subscription.SubscriptionItem item = Subscription.SubscriptionItem.builder()
                    .productId(UUID.randomUUID())
                    .productName("Null Price Item")
                    .quantity(1)
                    .unitPrice(null)
                    .build();

            UserSubscriptionItemResponse result = mapper.toItemResponse(item);

            assertNotNull(result);
            assertNull(result.unitPrice());
        }

        @ParameterizedTest
        @MethodSource("provideItemScenarios")
        void toItemResponse_MappingScenarios(String description, Subscription.SubscriptionItem item) {
            UserSubscriptionItemResponse result = mapper.toItemResponse(item);

            if (item == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideItemScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null item", null},
                    new Object[]{"T02: [CF] Full item", Subscription.SubscriptionItem.builder()
                            .productId(UUID.randomUUID())
                            .productName("Full Item")
                            .quantity(5)
                            .unitPrice(new BigDecimal("99.90"))
                            .build()},
                    new Object[]{"T03: [BC] Minimal item", Subscription.SubscriptionItem.builder()
                            .productId(UUID.randomUUID())
                            .productName("Min")
                            .quantity(1)
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("UserSubscriptionMapper - Integration Tests")
    class IntegrationTests {

        @Test
        void roundTrip_SubscriptionToResponseToItem_MatchesOriginal() {
            UUID subscriptionId = UUID.randomUUID();
            UUID productId1 = UUID.randomUUID();
            UUID productId2 = UUID.randomUUID();

            Subscription subscription = Subscription.builder()
                    .id(subscriptionId)
                    .planId(UUID.randomUUID())
                    .planName("Integration Test Plan")
                    .status("ACTIVE")
                    .totalPrice(new BigDecimal("100.00"))
                    .items(List.of(
                            Subscription.SubscriptionItem.builder()
                                    .productId(productId1)
                                    .productName("Item One")
                                    .quantity(2)
                                    .unitPrice(new BigDecimal("30.00"))
                                    .build(),
                            Subscription.SubscriptionItem.builder()
                                    .productId(productId2)
                                    .productName("Item Two")
                                    .quantity(1)
                                    .unitPrice(new BigDecimal("40.00"))
                                    .build()
                    ))
                    .build();

            UserSubscriptionResponse response = mapper.toResponse(subscription);

            assertNotNull(response);
            assertEquals(subscriptionId, response.id());
            assertEquals(2, response.items().size());

            UserSubscriptionItemResponse item1 = mapper.toItemResponse(subscription.getItems().get(0));
            UserSubscriptionItemResponse item2 = mapper.toItemResponse(subscription.getItems().get(1));

            assertNotNull(item1);
            assertEquals(productId1, item1.productId());
            assertEquals("Item One", item1.productName());
            assertNotNull(item2);
            assertEquals(productId2, item2.productId());
            assertEquals("Item Two", item2.productName());
        }
    }
}