package com.atelie.ecommerce.application.mapper;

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

import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanProductEntity;

class SubscriptionPlanMapperDDTTest {

    @Nested
    @DisplayName("SubscriptionPlanMapper - toDomain Tests")
    class ToDomainTests {

        @Test
        void toDomain_NullEntity_ReturnsNull() {
            SubscriptionPlan result = SubscriptionPlanMapper.toDomain(null);
            assertNull(result);
        }

        @Test
        void toDomain_CompleteEntity_MapsAllFields() {
            UUID planId = UUID.randomUUID();
            UUID ruleId = UUID.randomUUID();
            UUID productId = UUID.randomUUID();

            SubscriptionFrequencyRuleEntity frequencyRule = SubscriptionFrequencyRuleEntity.builder()
                    .id(ruleId)
                    .frequency("MONTHLY")
                    .discountPercentage(new BigDecimal("10.0"))
                    .build();

            ProductEntity product = ProductEntity.builder()
                    .id(productId)
                    .title("Test Product")
                    .build();

            SubscriptionPlanProductEntity productEntity = SubscriptionPlanProductEntity.builder()
                    .planProductId(new SubscriptionPlanProductEntity.SubscriptionPlanProductId(planId, productId))
                    .product(product)
                    .quantity(5)
                    .price(new BigDecimal("99.90"))
                    .build();

            SubscriptionPlanEntity entity = SubscriptionPlanEntity.builder()
                    .id(planId)
                    .type("CUSTOMIZABLE")
                    .name("Premium Plan")
                    .description("Premium subscription plan")
                    .detailedDescription("Detailed description here")
                    .imageUrl("https://example.com/plan.png")
                    .basePrice(new BigDecimal("99.90"))
                    .minProducts(1)
                    .maxProducts(10)
                    .isCouponPack(true)
                    .couponBundleCount(5)
                    .couponDiscountPercentage(new BigDecimal("15.0"))
                    .couponValidityDays(30)
                    .active(true)
                    .frequencyRules(List.of(frequencyRule))
                    .products(List.of(productEntity))
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            SubscriptionPlan result = SubscriptionPlanMapper.toDomain(entity);

            assertNotNull(result);
            assertEquals(planId, result.getId());
            assertEquals("CUSTOMIZABLE", result.getType());
            assertEquals("Premium Plan", result.getName());
            assertEquals("Premium subscription plan", result.getDescription());
            assertEquals("Detailed description here", result.getDetailedDescription());
            assertEquals("https://example.com/plan.png", result.getImageUrl());
            assertEquals(new BigDecimal("99.90"), result.getBasePrice());
            assertEquals(1, result.getMinProducts());
            assertEquals(10, result.getMaxProducts());
            assertTrue(result.getIsCouponPack());
            assertEquals(5, result.getCouponBundleCount());
            assertEquals(new BigDecimal("15.0"), result.getCouponDiscountPercentage());
            assertEquals(30, result.getCouponValidityDays());
            assertTrue(result.getActive());
            assertNotNull(result.getFrequencyRules());
            assertEquals(1, result.getFrequencyRules().size());
            assertEquals("MONTHLY", result.getFrequencyRules().get(0).getFrequency());
            assertEquals(new BigDecimal("10.0"), result.getFrequencyRules().get(0).getDiscountPercentage());
            assertNotNull(result.getProducts());
            assertEquals(1, result.getProducts().size());
            assertEquals(productId, result.getProducts().get(0).getProductId());
            assertEquals("Test Product", result.getProducts().get(0).getProductName());
            assertEquals(new BigDecimal("99.90"), result.getProducts().get(0).getPrice());
            assertEquals(5, result.getProducts().get(0).getQuantity());
        }

        @Test
        void toDomain_NullFrequencyRules_EmptyList() {
            SubscriptionPlanEntity entity = SubscriptionPlanEntity.builder()
                    .id(UUID.randomUUID())
                    .type("FIXED")
                    .name("Basic Plan")
                    .frequencyRules(null)
                    .build();

            SubscriptionPlan result = SubscriptionPlanMapper.toDomain(entity);

            assertNotNull(result);
            assertNotNull(result.getFrequencyRules());
            assertTrue(result.getFrequencyRules().isEmpty());
        }

        @Test
        void toDomain_NullProducts_EmptyList() {
            SubscriptionPlanEntity entity = SubscriptionPlanEntity.builder()
                    .id(UUID.randomUUID())
                    .type("FIXED")
                    .name("Basic Plan")
                    .products(null)
                    .build();

            SubscriptionPlan result = SubscriptionPlanMapper.toDomain(entity);

            assertNotNull(result);
            assertNotNull(result.getProducts());
            assertTrue(result.getProducts().isEmpty());
        }

        @Test
        void toDomain_ProductWithNullProductEntity_SkipsProduct() {
            UUID planId = UUID.randomUUID();

            SubscriptionPlanProductEntity productEntity = SubscriptionPlanProductEntity.builder()
                    .planProductId(new SubscriptionPlanProductEntity.SubscriptionPlanProductId(planId, UUID.randomUUID()))
                    .product(null)
                    .quantity(1)
                    .price(new BigDecimal("50.00"))
                    .build();

            SubscriptionPlanEntity entity = SubscriptionPlanEntity.builder()
                    .id(planId)
                    .type("FIXED")
                    .name("Test Plan")
                    .products(List.of(productEntity))
                    .build();

            SubscriptionPlan result = SubscriptionPlanMapper.toDomain(entity);

            assertNotNull(result);
            assertNotNull(result.getProducts());
            assertEquals(1, result.getProducts().size());
            assertNull(result.getProducts().get(0).getProductId());
            assertNull(result.getProducts().get(0).getProductName());
        }

        @ParameterizedTest
        @MethodSource("provideMapperScenarios")
        void toDomain_MappingScenarios(String description, SubscriptionPlanEntity entity) {
            SubscriptionPlan result = SubscriptionPlanMapper.toDomain(entity);

            if (entity == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(entity.getId(), result.getId());
                assertEquals(entity.getName(), result.getName());
                assertEquals(entity.getType(), result.getType());
                assertEquals(entity.getDescription(), result.getDescription());
                assertEquals(entity.getDetailedDescription(), result.getDetailedDescription());
                assertEquals(entity.getImageUrl(), result.getImageUrl());
                assertEquals(entity.getBasePrice(), result.getBasePrice());
                assertEquals(entity.getMinProducts(), result.getMinProducts());
                assertEquals(entity.getMaxProducts(), result.getMaxProducts());
                assertEquals(entity.getIsCouponPack(), result.getIsCouponPack());
                assertEquals(entity.getCouponBundleCount(), result.getCouponBundleCount());
                assertEquals(entity.getCouponDiscountPercentage(), result.getCouponDiscountPercentage());
                assertEquals(entity.getCouponValidityDays(), result.getCouponValidityDays());
                assertEquals(entity.getActive(), result.getActive());
            }
        }

        static Stream<Object[]> provideMapperScenarios() {
            UUID planId = UUID.randomUUID();

            SubscriptionPlanEntity minimalEntity = SubscriptionPlanEntity.builder()
                    .id(planId)
                    .type("FIXED")
                    .name("Minimal Plan")
                    .build();

            SubscriptionPlanEntity fullEntity = SubscriptionPlanEntity.builder()
                    .id(planId)
                    .type("CUSTOMIZABLE")
                    .name("Full Plan")
                    .description("Description")
                    .detailedDescription("Detailed")
                    .imageUrl("http://image.url")
                    .basePrice(new BigDecimal("100.00"))
                    .minProducts(1)
                    .maxProducts(5)
                    .isCouponPack(true)
                    .couponBundleCount(10)
                    .couponDiscountPercentage(new BigDecimal("20.0"))
                    .couponValidityDays(45)
                    .active(true)
                    .frequencyRules(List.of(
                            SubscriptionFrequencyRuleEntity.builder()
                                    .id(UUID.randomUUID())
                                    .frequency("WEEKLY")
                                    .discountPercentage(new BigDecimal("5.0"))
                                    .build()))
                    .products(List.of(
                            SubscriptionPlanProductEntity.builder()
                                    .planProductId(new SubscriptionPlanProductEntity.SubscriptionPlanProductId(planId, UUID.randomUUID()))
                                    .product(ProductEntity.builder().id(UUID.randomUUID()).title("Product").build())
                                    .quantity(2)
                                    .price(new BigDecimal("25.00"))
                                    .build()))
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            return Stream.of(
                new Object[]{"T01: [CF] Null entity", null},
                new Object[]{"T02: [CF] Entity with all fields", fullEntity},
                new Object[]{"T03: [BC] Entity with minimal fields", minimalEntity}
            );
        }
    }

    @Nested
    @DisplayName("SubscriptionPlan - getTitle Tests")
    class GetTitleTests {

        @Test
        void getTitle_ReturnsName() {
            SubscriptionPlan plan = SubscriptionPlan.builder()
                    .name("Test Plan")
                    .build();

            assertEquals("Test Plan", plan.getTitle());
        }

        @Test
        void setTitle_SetsName() {
            SubscriptionPlan plan = SubscriptionPlan.builder()
                    .build();

            plan.setTitle("New Title");

            assertEquals("New Title", plan.getName());
        }
    }
}
