package com.atelie.ecommerce.api.marketing.mapper;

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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.atelie.ecommerce.application.dto.marketing.CouponRequestDTO;
import com.atelie.ecommerce.application.dto.marketing.CouponResponseDTO;
import com.atelie.ecommerce.application.dto.marketing.CouponValidationResponse;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;

@SpringBootTest(classes = com.atelie.ecommerce.EcommerceApplication.class)
class MarketingMappersDDTTest {

    @Autowired
    private CouponMapper couponMapper;

    @Nested
    @DisplayName("CouponMapper - toEntity Tests")
    class ToEntityTests {

        @Test
        void toEntity_NullRequest_ReturnsNull() {
            Coupon result = couponMapper.toEntity(null);
            assertNull(result);
        }

        @Test
        void toEntity_CompleteRequest_MapsAllFields() {
            CouponRequestDTO request = CouponRequestDTO.builder()
                    .code("SUMMER25")
                    .type(Coupon.CouponType.PERCENTAGE)
                    .value(new BigDecimal("25.0"))
                    .minPurchaseValue(new BigDecimal("100.00"))
                    .maxUsage(100)
                    .usageLimitPerUser(2)
                    .expiresAt(LocalDateTime.of(2026, 12, 31, 23, 59))
                    .active(true)
                    .isPublic(true)
                    .requiresSubscription(false)
                    .validProductIds(List.of(UUID.randomUUID()))
                    .build();

            Coupon result = couponMapper.toEntity(request);

            assertNotNull(result);
            assertEquals("SUMMER25", result.getCode());
            assertEquals(Coupon.CouponType.PERCENTAGE, result.getType());
            assertEquals(new BigDecimal("25.0"), result.getValue());
            assertEquals(new BigDecimal("100.00"), result.getMinPurchaseValue());
            assertEquals(100, result.getUsageLimit());
            assertEquals(2, result.getUsageLimitPerUser());
            assertEquals(LocalDateTime.of(2026, 12, 31, 23, 59), result.getEndDate());
            assertTrue(result.getActive());
            assertTrue(result.getIsPublic());
            assertFalse(result.getRequiresSubscription());
            assertNotNull(result.getValidProductIds());
        }

        @Test
        void toEntity_RequestWithoutOptionalFields_MapsRequired() {
            CouponRequestDTO request = CouponRequestDTO.builder()
                    .code("BASIC10")
                    .type(Coupon.CouponType.FIXED)
                    .value(new BigDecimal("10.00"))
                    .build();

            Coupon result = couponMapper.toEntity(request);

            assertNotNull(result);
            assertEquals("BASIC10", result.getCode());
            assertEquals(Coupon.CouponType.FIXED, result.getType());
            assertEquals(new BigDecimal("10.00"), result.getValue());
            assertNull(result.getMinPurchaseValue());
            assertNull(result.getUsageLimit());
            assertNull(result.getUsageLimitPerUser());
            assertNull(result.getEndDate());
            assertNull(result.getActive());
            assertFalse(result.getIsPublic());
        }

        @ParameterizedTest
        @MethodSource("provideRequestScenarios")
        void toEntity_MappingScenarios(String description, CouponRequestDTO request) {
            Coupon result = couponMapper.toEntity(request);

            if (request == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
                assertEquals(request.getCode(), result.getCode());
            }
        }

        static Stream<Object[]> provideRequestScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null request", null},
                    new Object[]{"T02: [CF] Full request", CouponRequestDTO.builder()
                            .code("FULLCOUPON")
                            .type(Coupon.CouponType.PERCENTAGE)
                            .value(new BigDecimal("50.0"))
                            .minPurchaseValue(new BigDecimal("200.00"))
                            .maxUsage(50)
                            .usageLimitPerUser(1)
                            .expiresAt(LocalDateTime.of(2026, 6, 30, 0, 0))
                            .active(true)
                            .isPublic(true)
                            .requiresSubscription(false)
                            .build()},
                    new Object[]{"T03: [BC] Minimal request", CouponRequestDTO.builder()
                            .code("MIN")
                            .type(Coupon.CouponType.FIXED)
                            .value(new BigDecimal("5.00"))
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("CouponMapper - toResponse Tests")
    class ToResponseTests {

        @Test
        void toResponse_NullCoupon_ReturnsNull() {
            CouponResponseDTO result = couponMapper.toResponse(null);
            assertNull(result);
        }

        @Test
        void toResponse_CompleteCoupon_MapsAllFields() {
            UUID couponId = UUID.randomUUID();
            LocalDateTime now = LocalDateTime.now();

            Coupon coupon = Coupon.builder()
                    .id(couponId)
                    .code("DISCOUNT30")
                    .type(Coupon.CouponType.PERCENTAGE)
                    .value(new BigDecimal("30.0"))
                    .minPurchaseValue(new BigDecimal("150.00"))
                    .startDate(now.minusDays(10))
                    .endDate(now.plusDays(20))
                    .active(true)
                    .usageLimit(200)
                    .usedCount(50)
                    .usageLimitPerUser(3)
                    .isPublic(true)
                    .requiresSubscription(false)
                    .build();

            CouponResponseDTO result = couponMapper.toResponse(coupon);

            assertNotNull(result);
            assertEquals(couponId, result.getId());
            assertEquals("DISCOUNT30", result.getCode());
            assertNull(result.getDescription());
            assertEquals("PERCENTAGE", result.getType());
            assertEquals(new BigDecimal("30.0"), result.getValue());
            assertEquals(new BigDecimal("150.00"), result.getMinPurchaseValue());
            assertNotNull(result.getStartDate());
            assertNotNull(result.getEndDate());
            assertTrue(result.getActive());
            assertEquals(200, result.getUsageLimit());
            assertEquals(50, result.getUsedCount());
            assertEquals(3, result.getUsageLimitPerUser());
            assertTrue(result.getIsPublic());
            assertFalse(result.getRequiresSubscription());
        }

        @Test
        void toResponse_CouponWithNullType_DefaultsToFixed() {
            Coupon coupon = Coupon.builder()
                    .id(UUID.randomUUID())
                    .code("TEST")
                    .type(null)
                    .value(new BigDecimal("10.00"))
                    .active(true)
                    .build();

            CouponResponseDTO result = couponMapper.toResponse(coupon);

            assertNotNull(result);
            assertEquals("FIXED", result.getType());
        }

        @Test
        void toResponse_CouponWithNullUsedCount_DefaultsToZero() {
            Coupon coupon = Coupon.builder()
                    .id(UUID.randomUUID())
                    .code("TEST")
                    .value(new BigDecimal("15.00"))
                    .active(true)
                    .usedCount(null)
                    .usageLimit(100)
                    .build();

            CouponResponseDTO result = couponMapper.toResponse(coupon);

            assertNotNull(result);
            assertEquals(0, result.getUsedCount());
        }

        @Test
        void toResponse_InactiveCoupon_MapsCorrectly() {
            Coupon coupon = Coupon.builder()
                    .id(UUID.randomUUID())
                    .code("INACTIVE")
                    .value(new BigDecimal("20.00"))
                    .active(false)
                    .build();

            CouponResponseDTO result = couponMapper.toResponse(coupon);

            assertNotNull(result);
            assertFalse(result.getActive());
        }

        @ParameterizedTest
        @MethodSource("provideCouponScenarios")
        void toResponse_CouponScenarios(String description, Coupon coupon) {
            CouponResponseDTO result = couponMapper.toResponse(coupon);

            if (coupon == null) {
                assertNull(result);
            } else {
                assertNotNull(result);
            }
        }

        static Stream<Object[]> provideCouponScenarios() {
            return Stream.of(
                    new Object[]{"T01: [CF] Null coupon", null},
                    new Object[]{"T02: [CF] Full coupon", Coupon.builder()
                            .id(UUID.randomUUID())
                            .code("FULLCOUPON")
                            .type(Coupon.CouponType.PERCENTAGE)
                            .value(new BigDecimal("40.0"))
                            .minPurchaseValue(new BigDecimal("300.00"))
                            .startDate(LocalDateTime.now().minusDays(5))
                            .endDate(LocalDateTime.now().plusDays(30))
                            .active(true)
                            .usageLimit(500)
                            .usedCount(100)
                            .usageLimitPerUser(5)
                            .isPublic(false)
                            .requiresSubscription(true)
                            .build()},
                    new Object[]{"T03: [BC] Minimal coupon", Coupon.builder()
                            .id(UUID.randomUUID())
                            .code("MIN")
                            .value(new BigDecimal("5.00"))
                            .build()}
            );
        }
    }

    @Nested
    @DisplayName("CouponMapper - toValidationResponse Tests")
    class ToValidationResponseTests {

        @Test
        void toValidationResponse_ValidResult_MapsAllFields() {
            Coupon coupon = Coupon.builder()
                    .id(UUID.randomUUID())
                    .code("VALID")
                    .value(new BigDecimal("25.00"))
                    .active(true)
                    .build();

            CouponValidationResult validationResult = new CouponValidationResult(
                    true,
                    "Coupon applied successfully",
                    coupon,
                    new BigDecimal("25.00")
            );

            BigDecimal finalTotal = new BigDecimal("75.00");

            CouponValidationResponse result = couponMapper.toValidationResponse(validationResult, finalTotal);

            assertNotNull(result);
            assertTrue(result.valid());
            assertEquals("Coupon applied successfully", result.message());
            assertNotNull(result.coupon());
            assertEquals("VALID", result.coupon().getCode());
            assertEquals(new BigDecimal("25.00"), result.discountAmount());
            assertEquals(new BigDecimal("75.00"), result.finalTotal());
        }

        @Test
        void toValidationResponse_InvalidResult_NullCoupon() {
            CouponValidationResult validationResult = new CouponValidationResult(
                    false,
                    "Coupon expired",
                    null,
                    BigDecimal.ZERO
            );

            BigDecimal finalTotal = new BigDecimal("100.00");

            CouponValidationResponse result = couponMapper.toValidationResponse(validationResult, finalTotal);

            assertNotNull(result);
            assertFalse(result.valid());
            assertEquals("Coupon expired", result.message());
            assertNull(result.coupon());
            assertEquals(BigDecimal.ZERO, result.discountAmount());
            assertEquals(new BigDecimal("100.00"), result.finalTotal());
        }

        @Test
        void toValidationResponse_NullResult_NullCoupon() {
            CouponValidationResponse result = couponMapper.toValidationResponse(null, new BigDecimal("100.00"));

            assertNotNull(result);
            assertFalse(result.valid());
            assertNull(result.coupon());
        }

        @Test
        void toValidationResponse_ZeroDiscount_MapsCorrectly() {
            Coupon coupon = Coupon.builder()
                    .id(UUID.randomUUID())
                    .code("ZERO")
                    .value(BigDecimal.ZERO)
                    .active(true)
                    .build();

            CouponValidationResult validationResult = new CouponValidationResult(
                    true,
                    "No discount",
                    coupon,
                    BigDecimal.ZERO
            );

            BigDecimal finalTotal = new BigDecimal("100.00");

            CouponValidationResponse result = couponMapper.toValidationResponse(validationResult, finalTotal);

            assertNotNull(result);
            assertTrue(result.valid());
            assertEquals(BigDecimal.ZERO, result.discountAmount());
            assertEquals(new BigDecimal("100.00"), result.finalTotal());
        }
    }

    @Nested
    @DisplayName("CouponMapper - Round Trip Tests")
    class RoundTripTests {

        @Test
        void roundTrip_RequestToEntityToResponse_MatchesCode() {
            CouponRequestDTO request = CouponRequestDTO.builder()
                    .code("ROUNDTRIP")
                    .type(Coupon.CouponType.PERCENTAGE)
                    .value(new BigDecimal("15.0"))
                    .minPurchaseValue(new BigDecimal("50.00"))
                    .build();

            Coupon entity = couponMapper.toEntity(request);
            CouponResponseDTO response = couponMapper.toResponse(entity);

            assertNotNull(entity);
            assertNotNull(response);
            assertEquals(request.getCode(), response.getCode());
            assertEquals(request.getType().name(), response.getType());
            assertEquals(request.getValue(), response.getValue());
        }

        @Test
        void roundTrip_MultipleConversions_PreservesData() {
            CouponRequestDTO original = CouponRequestDTO.builder()
                    .code("PRESERVE")
                    .type(Coupon.CouponType.FIXED)
                    .value(new BigDecimal("20.00"))
                    .minPurchaseValue(new BigDecimal("200.00"))
                    .maxUsage(1000)
                    .usageLimitPerUser(10)
                    .isPublic(true)
                    .build();

            Coupon entity = couponMapper.toEntity(original);
            CouponResponseDTO response = couponMapper.toResponse(entity);

            assertNotNull(response);
            assertEquals(original.getCode(), response.getCode());
            assertEquals(original.getType().name(), response.getType());
            assertEquals(original.getValue(), response.getValue());
            assertEquals(original.getMinPurchaseValue(), response.getMinPurchaseValue());
            assertEquals(original.getMaxUsage(), response.getUsageLimit());
            assertEquals(original.getUsageLimitPerUser(), response.getUsageLimitPerUser());
            assertEquals(original.getIsPublic(), response.getIsPublic());
        }
    }
}
