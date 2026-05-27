package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.security.UserPrincipal;
import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;
import com.atelie.ecommerce.domain.marketing.gateway.CouponUserUsageGateway;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.subscription.service.SubscriptionValidationService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CouponServiceDDTTest {

    @Mock
    private CouponGateway couponGateway;

    @Mock
    private ProductVariantRepository variantRepository;

    @Mock
    private CouponUserUsageGateway couponUserUsageGateway;

	@Mock
	private SubscriptionValidationService subscriptionValidationService;

	@Mock
	private AffiliateCouponService affiliateCouponService;

	@Mock
	private UserPrincipal principal;

    @InjectMocks
    private CouponService couponService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final UUID OTHER_USER_ID = UUID.randomUUID();
    private static final UUID THIRD_USER_ID = UUID.randomUUID();
    private static final UUID COUPON_ID = UUID.randomUUID();
    private static final UUID PRODUCT_ID = UUID.randomUUID();
    private static final String CODE = "SAVE10";

    private Coupon buildValidFixedCoupon() {
        return Coupon.builder()
                .id(COUPON_ID)
                .code(CODE)
                .type(CouponType.FIXED)
                .value(BigDecimal.TEN)
                .active(true)
                .endDate(LocalDateTime.now().plusDays(30))
                .usageLimit(100)
                .usedCount(0)
                .isPublic(true)
                .ownerId(OTHER_USER_ID)
                .usageLimitPerUser(null)
                .minPurchaseValue(null)
                .validProductIds(new ArrayList<>())
                .requiresSubscription(false)
                .build();
    }

    private Coupon buildValidPercentageCoupon() {
        return Coupon.builder()
                .id(COUPON_ID)
                .code("PCT20")
                .type(CouponType.PERCENTAGE)
                .value(BigDecimal.valueOf(20))
                .active(true)
                .endDate(LocalDateTime.now().plusDays(30))
                .usageLimit(100)
                .usedCount(0)
                .isPublic(true)
                .ownerId(OTHER_USER_ID)
                .usageLimitPerUser(null)
                .minPurchaseValue(null)
                .validProductIds(new ArrayList<>())
                .requiresSubscription(false)
                .build();
    }

    @Nested
    @DisplayName("[CF] Happy Path - Create")
    class CreateHappyPath {

        @Test
        @DisplayName("[CF] create valid coupon")
        void createValidCoupon() {
            Coupon coupon = new Coupon();
            coupon.setCode(CODE);
            coupon.setType(CouponType.FIXED);
            coupon.setValue(BigDecimal.TEN);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Coupon result = couponService.create(coupon);

            assertNotNull(result);
            assertEquals(CODE, result.getCode());
            assertEquals(0, result.getUsedCount());
            assertEquals(true, result.getActive());
            assertEquals(true, result.getIsPublic());
            verify(couponGateway).save(coupon);
        }

        @Test
        @DisplayName("[CF] create valid percentage coupon")
        void createValidPercentageCoupon() {
                Coupon coupon = new Coupon();
                coupon.setCode("PCT25");
                coupon.setType(CouponType.PERCENTAGE);
                coupon.setValue(BigDecimal.valueOf(25));

                when(couponGateway.findByCode("PCT25")).thenReturn(Optional.empty());
                when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

                Coupon result = couponService.create(coupon);

                assertNotNull(result);
                assertEquals("PCT25", result.getCode());
        }

        @Test
        @DisplayName("[CF] create valid fixed coupon at max R$15")
        void createValidFixedCouponAtMax() {
                Coupon coupon = new Coupon();
                coupon.setCode("FIX15");
                coupon.setType(CouponType.FIXED);
                coupon.setValue(new BigDecimal("15"));

                when(couponGateway.findByCode("FIX15")).thenReturn(Optional.empty());
                when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

                Coupon result = couponService.create(coupon);

                assertNotNull(result);
                assertEquals(new BigDecimal("15"), result.getValue());
        }

        @Test
        @DisplayName("[CF] create coupon with pre-set defaults")
        void createCouponWithPreSetDefaults() {
            Coupon coupon = new Coupon();
            coupon.setCode(CODE);
            coupon.setType(CouponType.FIXED);
            coupon.setValue(BigDecimal.TEN);
            coupon.setUsedCount(5);
            coupon.setActive(false);
            coupon.setIsPublic(false);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Coupon result = couponService.create(coupon);

            assertEquals(5, result.getUsedCount());
            assertEquals(false, result.getActive());
            assertEquals(false, result.getIsPublic());
        }
    }

    @Nested
    @DisplayName("[BC] Boundary - Create")
    class CreateBoundary {

        @Test
        @DisplayName("[BC] create with max percentage value 25%")
        void createWithMaxPercentageValue() {
                Coupon coupon = new Coupon();
                coupon.setCode("MAXPCT");
                coupon.setType(CouponType.PERCENTAGE);
                coupon.setValue(new BigDecimal("25"));

                when(couponGateway.findByCode("MAXPCT")).thenReturn(Optional.empty());
                when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

                Coupon result = couponService.create(coupon);
                assertNotNull(result);
        }

        @Test
        @DisplayName("[BC] create with percentage over 25% throws exception")
        void createWithPercentageOver25() {
                Coupon coupon = new Coupon();
                coupon.setCode("OVER25");
                coupon.setType(CouponType.PERCENTAGE);
                coupon.setValue(new BigDecimal("26"));

                when(couponGateway.findByCode("OVER25")).thenReturn(Optional.empty());

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
                assertEquals("Desconto máximo permitido é 25%", ex.getMessage());
        }

        @Test
        @DisplayName("[BC] create with percentage exactly 25.01 throws exception")
        void createWithPercentage25_01() {
                Coupon coupon = new Coupon();
                coupon.setCode("OVER25B");
                coupon.setType(CouponType.PERCENTAGE);
                coupon.setValue(new BigDecimal("25.01"));

                when(couponGateway.findByCode("OVER25B")).thenReturn(Optional.empty());

                assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
        }

        @Test
        @DisplayName("[BC] create with fixed value over R$15 throws exception")
        void createWithFixedValueOver15() {
                Coupon coupon = new Coupon();
                coupon.setCode("FIXOVER");
                coupon.setType(CouponType.FIXED);
                coupon.setValue(new BigDecimal("15.01"));

                when(couponGateway.findByCode("FIXOVER")).thenReturn(Optional.empty());

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
                assertEquals("Valor fixo máximo permitido é R$ 15,00", ex.getMessage());
        }

        @Test
        @DisplayName("[BC] create with fixed value exactly R$16 throws exception")
        void createWithFixedValue16() {
                Coupon coupon = new Coupon();
                coupon.setCode("FIX16");
                coupon.setType(CouponType.FIXED);
                coupon.setValue(new BigDecimal("16"));

                when(couponGateway.findByCode("FIX16")).thenReturn(Optional.empty());

                assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
        }

        @Test
        @DisplayName("[BC] create with zero value throws exception")
        void createWithZeroValue() {
                Coupon coupon = new Coupon();
                coupon.setCode("ZEROVAL");
                coupon.setType(CouponType.PERCENTAGE);
                coupon.setValue(BigDecimal.ZERO);

                when(couponGateway.findByCode("ZEROVAL")).thenReturn(Optional.empty());

                assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
        }

        @Test
        @DisplayName("[BC] create with negative value throws exception")
        void createWithNegativeValue() {
                Coupon coupon = new Coupon();
                coupon.setCode("NEGVAL");
                coupon.setType(CouponType.FIXED);
                coupon.setValue(new BigDecimal("-1"));

                when(couponGateway.findByCode("NEGVAL")).thenReturn(Optional.empty());

                assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
        }

        @Test
        @DisplayName("[BC] create with duplicate code throws exception")
        void createWithDuplicateCode() {
            Coupon coupon = new Coupon();
            coupon.setCode(CODE);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
            assertEquals("Código de cupom já existe.", ex.getMessage());
        }
    }

    @Nested
    @DisplayName("[FI] Infrastructure Failures - Create")
    class CreateInfrastructureFailures {

        @Test
        @DisplayName("[FI] create gateway save error")
        void createGatewaySaveError() {
            Coupon coupon = new Coupon();
            coupon.setCode(CODE);
            coupon.setType(CouponType.FIXED);
            coupon.setValue(BigDecimal.TEN);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
            when(couponGateway.save(any())).thenThrow(new RuntimeException("DB connection failed"));

            assertThrows(RuntimeException.class, () -> couponService.create(coupon));
        }
    }

    @Nested
    @DisplayName("Validate Method - Parameterized DDT")
    class ValidateDDT {

        record ValidateTestData(
                String displayName,
                String category,
                String code,
                CouponType type,
                BigDecimal value,
                Boolean active,
                LocalDateTime endDate,
                Integer usageLimit,
                Integer usedCount,
                Boolean isPublic,
                UUID ownerId,
                Integer usageLimitPerUser,
                BigDecimal minPurchaseValue,
                List<UUID> validProductIds,
                Boolean requiresSubscription,
                UUID userId,
                BigDecimal cartTotal,
                List<String> cartProductIds,
                boolean hasActiveSubscription,
                int userUsageCount,
                boolean expectedValid,
                String expectedMessage
        ) {}

        static Stream<Arguments> validateScenarios() {
            UUID ownerId = OTHER_USER_ID;
            UUID otherUser = UUID.randomUUID();
            UUID prodA = UUID.randomUUID();
            UUID prodB = UUID.randomUUID();

            return Stream.of(
                    Arguments.of(new ValidateTestData(
                            "[CF] valid FIXED coupon", "CF", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, true, null
                    )),
                    Arguments.of(new ValidateTestData(
                            "[CF] valid PERCENTAGE coupon", "CF", "PCT20", CouponType.PERCENTAGE, BigDecimal.valueOf(20),
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, true, null
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] expired coupon", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().minusDays(1), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "Este cupom expirou."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] usage limit reached", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 5, 5, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "Este cupom atingiu o limite de uso."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] per-user limit reached", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            2, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 2, false, "Você atingiu o limite de uso deste cupom."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] per-user limit not reached", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            3, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 1, true, null
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] min purchase not met", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, BigDecimal.valueOf(200), new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "Valor mínimo para este cupom: R$ 200"
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] min purchase exactly met", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, BigDecimal.valueOf(100), new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, true, null
                    )),
                    Arguments.of(new ValidateTestData(
                            "[FE] inactive coupon throws NotFoundException", "FE", CODE, CouponType.FIXED, BigDecimal.TEN,
                            false, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "NOT_FOUND"
                    )),
                    Arguments.of(new ValidateTestData(
                            "[FE] coupon not found throws NotFoundException", "FE", "MISSING", CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "NOT_FOUND"
                    )),
                    Arguments.of(new ValidateTestData(
                            "[SI] XSS in code", "SI", "<script>alert('xss')</script>", CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "NOT_FOUND"
                    )),
                    Arguments.of(new ValidateTestData(
                            "[SA] exclusive coupon non-owner", "SA", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, false, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "Este cupom é exclusivo."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[SA] creator cannot use own coupon", "SA", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), false, ownerId, BigDecimal.valueOf(100),
                            null, false, 0, false, "Criadores não podem usar seus próprios cupons."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[SD] auto-purchase block - owner of public coupon", "SD", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), false, ownerId, BigDecimal.valueOf(100),
                            null, false, 0, false, "Criadores não podem usar seus próprios cupons."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] product restriction - empty cart", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, List.of(prodA), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "Este cupom é válido apenas para produtos específicos."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] product restriction - product not in list", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, List.of(prodB), false, otherUser, BigDecimal.valueOf(100),
                            List.of(prodA.toString()), false, 0, false, "Este cupom não é válido para os produtos no seu carrinho."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] product restriction - valid product in cart", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, List.of(prodA), false, otherUser, BigDecimal.valueOf(100),
                            List.of(prodA.toString()), false, 0, true, null
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] subscription required but no subscription", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), true, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "Este cupom requer assinatura ativa."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] subscription required and has subscription", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            null, null, new ArrayList<>(), true, otherUser, BigDecimal.valueOf(100),
                            null, true, 0, true, null
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] usage limit at boundary - usedCount equals usageLimit", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 10, 10, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "Este cupom atingiu o limite de uso."
                    )),
                    Arguments.of(new ValidateTestData(
                            "[BC] usage limit at boundary - usedCount below usageLimit", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 10, 9, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, true, null
                    )),
                    // [BC] per-user limit = 1: first use ok ("1 vez por conta" — happy path)
                    Arguments.of(new ValidateTestData(
                            "[BC] per-user limit 1 - first use", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            1, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, true, null
                    )),
                    // [BC] per-user limit = 1: second use by the same user rejected ("1 vez por conta" — boundary)
                    Arguments.of(new ValidateTestData(
                            "[BC] per-user limit 1 - second use rejected", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            1, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 1, false, "Você atingiu o limite de uso deste cupom."
                    )),
                    // [BC] per-user limit is PER ACCOUNT, not global — a different user starts at 0 again
                    Arguments.of(new ValidateTestData(
                            "[BC] per-user limit 1 - isolated per account", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 100, 0, true, ownerId,
                            1, null, new ArrayList<>(), false, UUID.randomUUID(), BigDecimal.valueOf(100),
                            null, false, 0, true, null
                    )),
                    // [BC] usageLimit = 1 (global): one redemption consumes the coupon for everyone
                    Arguments.of(new ValidateTestData(
                            "[BC] global usage limit 1 - exhausted", "BC", CODE, CouponType.FIXED, BigDecimal.TEN,
                            true, LocalDateTime.now().plusDays(30), 1, 1, true, ownerId,
                            null, null, new ArrayList<>(), false, otherUser, BigDecimal.valueOf(100),
                            null, false, 0, false, "Este cupom atingiu o limite de uso."
                    ))
            );
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("validateScenarios")
        void validateDDT(ValidateTestData data) {
	if ("NOT_FOUND".equals(data.expectedMessage())) {
			when(couponGateway.findByCode(data.code())).thenReturn(Optional.empty());
			when(affiliateCouponService.validate(eq(data.code()), eq(data.userId()), any(BigDecimal.class)))
				.thenThrow(new NotFoundException("Cupom de afiliado não encontrado."));
			assertThrows(NotFoundException.class, () ->
				couponService.validate(data.code(), data.userId(), data.cartTotal(), data.cartProductIds()));
			return;
		}

            Coupon coupon = Coupon.builder()
                    .id(COUPON_ID)
                    .code(data.code())
                    .type(data.type())
                    .value(data.value())
                    .active(data.active())
                    .endDate(data.endDate())
                    .usageLimit(data.usageLimit())
                    .usedCount(data.usedCount())
                    .isPublic(data.isPublic())
                    .ownerId(data.ownerId())
                    .usageLimitPerUser(data.usageLimitPerUser())
                    .minPurchaseValue(data.minPurchaseValue())
                    .validProductIds(data.validProductIds())
                    .requiresSubscription(data.requiresSubscription())
                    .build();

            when(couponGateway.findByCode(data.code())).thenReturn(Optional.of(coupon));

            if (data.cartProductIds() != null) {
                for (String idStr : data.cartProductIds()) {
                    try {
                        UUID variantId = UUID.fromString(idStr);
                        ProductVariant variant = ProductVariant.builder().id(variantId).productId(variantId).build();
                        lenient().when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
                    } catch (Exception ignored) {
                    }
                }
            }

            if (data.usageLimitPerUser() != null && data.usageLimitPerUser() > 0) {
                lenient().when(couponUserUsageGateway.getUsageCount(COUPON_ID, data.userId()))
                        .thenReturn(data.userUsageCount());
            }

            if (Boolean.TRUE.equals(data.requiresSubscription())) {
                lenient().when(subscriptionValidationService.hasActiveSubscription(data.userId()))
                        .thenReturn(data.hasActiveSubscription());
            }

            CouponValidationResult result = couponService.validate(data.code(), data.userId(), data.cartTotal(), data.cartProductIds());

            assertEquals(data.expectedValid(), result.valid(), data.displayName());
            if (!data.expectedValid()) {
                assertEquals(data.expectedMessage(), result.message(), data.displayName());
            }

            if (data.expectedValid()) {
                assertNotNull(result.coupon());
                assertTrue(result.discountAmount().compareTo(BigDecimal.ZERO) > 0 || data.value().compareTo(BigDecimal.ZERO) == 0);

                if (CouponType.FIXED.equals(data.type())) {
                    BigDecimal expectedDiscount = data.value().min(data.cartTotal());
                    assertEquals(expectedDiscount, result.discountAmount());
                } else if (CouponType.PERCENTAGE.equals(data.type())) {
                    BigDecimal expectedDiscount = data.cartTotal().multiply(data.value())
                            .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                    assertEquals(expectedDiscount, result.discountAmount());
                }
            }
        }
    }

    @Nested
    @DisplayName("[FE] Domain Failures - Validate")
    class ValidateDomainFailures {

        @Test
        @DisplayName("[FE] inactive coupon throws NotFoundException on findByCode")
        void validateInactiveCoupon() {
	when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
		when(affiliateCouponService.validate(eq(CODE), eq(USER_ID), any(BigDecimal.class)))
			.thenThrow(new NotFoundException("Cupom de afiliado não encontrado."));
		assertThrows(NotFoundException.class, () ->
			couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100), null));
        }
    }

    @Nested
    @DisplayName("[CF] Happy Path - Update")
    class UpdateHappyPath {

        @Test
        @DisplayName("[CF] update valid coupon")
        void updateValidCoupon() {
            Coupon existing = buildValidFixedCoupon();
            Coupon details = new Coupon();
            details.setCode("NEWCODE");
            details.setType(CouponType.PERCENTAGE);
            details.setValue(BigDecimal.valueOf(25));
            details.setUsageLimit(50);
            details.setUsageLimitPerUser(5);
            details.setMinPurchaseValue(BigDecimal.valueOf(50));
            details.setStartDate(LocalDateTime.now());
            details.setEndDate(LocalDateTime.now().plusDays(60));
            details.setOwnerId(OTHER_USER_ID);
            details.setActive(true);
            details.setValidProductIds(new ArrayList<>());
            details.setIsPublic(true);
            details.setRequiresSubscription(false);

            when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Coupon result = couponService.update(COUPON_ID, details);

            assertEquals("NEWCODE", result.getCode());
            assertEquals(CouponType.PERCENTAGE, result.getType());
            assertEquals(BigDecimal.valueOf(25), result.getValue());
            assertEquals(50, result.getUsageLimit());
            assertEquals(5, result.getUsageLimitPerUser());
            assertEquals(BigDecimal.valueOf(50), result.getMinPurchaseValue());
            verify(couponGateway).save(any());
        }
    }

        @Nested
        @DisplayName("[FE] Domain Failures - Update")
        class UpdateDomainFailures {

  @Test
  @DisplayName("[FE] update not found")
  void updateNotFound() {
    Coupon details = new Coupon();
    details.setType(CouponType.PERCENTAGE);
    details.setValue(new BigDecimal("10"));
    when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.empty());

    NotFoundException ex = assertThrows(NotFoundException.class,
        () -> couponService.update(COUPON_ID, details));
    assertEquals("Cupom não encontrado.", ex.getMessage());
  }
        }

        @Nested
        @DisplayName("[BC] Boundary - Update Value Validation")
        class UpdateValueValidation {

                @Test
                @DisplayName("[BC] update with percentage over 25% throws exception")
                void updateWithPercentageOver25() {
                        Coupon existing = buildValidFixedCoupon();
                        Coupon details = new Coupon();
                        details.setCode("OVER25UPD");
                        details.setType(CouponType.PERCENTAGE);
                        details.setValue(new BigDecimal("26"));

                        when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));

                        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                        () -> couponService.update(COUPON_ID, details));
                        assertEquals("Desconto máximo permitido é 25%", ex.getMessage());
                        verify(couponGateway, never()).save(any());
                }

                @Test
                @DisplayName("[BC] update with fixed value over R$15 throws exception")
                void updateWithFixedValueOver15() {
                        Coupon existing = buildValidFixedCoupon();
                        Coupon details = new Coupon();
                        details.setCode("FIXOVERUPD");
                        details.setType(CouponType.FIXED);
                        details.setValue(new BigDecimal("15.01"));

                        when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));

                        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                        () -> couponService.update(COUPON_ID, details));
                        assertEquals("Valor fixo máximo permitido é R$ 15,00", ex.getMessage());
                        verify(couponGateway, never()).save(any());
                }

                @Test
                @DisplayName("[BC] update with percentage exactly 25% succeeds")
                void updateWithPercentageExactly25() {
                        Coupon existing = buildValidFixedCoupon();
                        Coupon details = new Coupon();
                        details.setCode("PCT25UPD");
                        details.setType(CouponType.PERCENTAGE);
                        details.setValue(new BigDecimal("25"));
                        details.setUsageLimit(50);
                        details.setUsageLimitPerUser(5);
                        details.setMinPurchaseValue(null);
                        details.setStartDate(null);
                        details.setEndDate(LocalDateTime.now().plusDays(60));
                        details.setOwnerId(null);
                        details.setActive(true);
                        details.setValidProductIds(new ArrayList<>());
                        details.setIsPublic(true);
                        details.setRequiresSubscription(false);

                        when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));
                        when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

                        Coupon result = couponService.update(COUPON_ID, details);

                        assertEquals(new BigDecimal("25"), result.getValue());
                        verify(couponGateway).save(any());
                }

                @Test
                @DisplayName("[BC] update with fixed value exactly R$15 succeeds")
                void updateWithFixedValueExactly15() {
                        Coupon existing = buildValidFixedCoupon();
                        Coupon details = new Coupon();
                        details.setCode("FIX15UPD");
                        details.setType(CouponType.FIXED);
                        details.setValue(new BigDecimal("15"));
                        details.setUsageLimit(50);
                        details.setUsageLimitPerUser(5);
                        details.setMinPurchaseValue(null);
                        details.setStartDate(null);
                        details.setEndDate(LocalDateTime.now().plusDays(60));
                        details.setOwnerId(null);
                        details.setActive(true);
                        details.setValidProductIds(new ArrayList<>());
                        details.setIsPublic(true);
                        details.setRequiresSubscription(false);

                        when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));
                        when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

                        Coupon result = couponService.update(COUPON_ID, details);

                        assertEquals(new BigDecimal("15"), result.getValue());
                        verify(couponGateway).save(any());
                }

                @Test
                @DisplayName("[BC] update with zero value throws exception")
                void updateWithZeroValue() {
                        Coupon existing = buildValidFixedCoupon();
                        Coupon details = new Coupon();
                        details.setCode("ZEROUPD");
                        details.setType(CouponType.PERCENTAGE);
                        details.setValue(BigDecimal.ZERO);

                        when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));

                        assertThrows(IllegalArgumentException.class, () -> couponService.update(COUPON_ID, details));
                        verify(couponGateway, never()).save(any());
                }

                @Test
                @DisplayName("[BC] update with negative value throws exception")
                void updateWithNegativeValue() {
                        Coupon existing = buildValidFixedCoupon();
                        Coupon details = new Coupon();
                        details.setCode("NEGUPD");
                        details.setType(CouponType.FIXED);
                        details.setValue(new BigDecimal("-5"));

                        when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));

                        assertThrows(IllegalArgumentException.class, () -> couponService.update(COUPON_ID, details));
                        verify(couponGateway, never()).save(any());
                }
        }

    @Nested
    @DisplayName("[FI] Infrastructure Failures - Update")
    class UpdateInfrastructureFailures {

        @Test
        @DisplayName("[FI] update gateway error")
        void updateGatewayError() {
            Coupon existing = buildValidFixedCoupon();
            Coupon details = new Coupon();
            details.setCode("NEWCODE");

            when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));
            when(couponGateway.save(any())).thenThrow(new RuntimeException("DB error"));

            assertThrows(RuntimeException.class, () -> couponService.update(COUPON_ID, details));
        }
    }

    @Nested
    @DisplayName("[CF] Happy Path - UpdateStatus")
    class UpdateStatusHappyPath {

        @Test
        @DisplayName("[CF] activate coupon")
        void activateCoupon() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setActive(false);

            when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Coupon result = couponService.updateStatus(COUPON_ID, true);

            assertEquals(true, result.getActive());
            verify(couponGateway).save(coupon);
        }

        @Test
        @DisplayName("[CF] deactivate coupon")
        void deactivateCoupon() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setActive(true);

            when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Coupon result = couponService.updateStatus(COUPON_ID, false);

            assertEquals(false, result.getActive());
            verify(couponGateway).save(coupon);
        }
    }

    @Nested
    @DisplayName("[FE] Domain Failures - UpdateStatus")
    class UpdateStatusDomainFailures {

        @Test
        @DisplayName("[FE] updateStatus not found")
        void updateStatusNotFound() {
            when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.empty());

            NotFoundException ex = assertThrows(NotFoundException.class,
                    () -> couponService.updateStatus(COUPON_ID, true));
            assertEquals("Cupom não encontrado.", ex.getMessage());
        }
    }

    @Nested
    @DisplayName("[CF] Happy Path - Delete")
    class DeleteHappyPath {

        @Test
        @DisplayName("[CF] delete existing coupon")
        void deleteExistingCoupon() {
            when(couponGateway.existsById(COUPON_ID)).thenReturn(true);

            couponService.delete(COUPON_ID);

            verify(couponGateway).deleteById(COUPON_ID);
        }
    }

    @Nested
    @DisplayName("[FE] Domain Failures - Delete")
    class DeleteDomainFailures {

        @Test
        @DisplayName("[FE] delete not found")
        void deleteNotFound() {
            when(couponGateway.existsById(COUPON_ID)).thenReturn(false);

            NotFoundException ex = assertThrows(NotFoundException.class,
                    () -> couponService.delete(COUPON_ID));
            assertEquals("Cupom não encontrado.", ex.getMessage());
            verify(couponGateway, never()).deleteById(any());
        }
    }

    @Nested
    @DisplayName("[CF] Happy Path - Increment/Decrement Usage")
    class UsageOperationsHappyPath {

        @Test
        @DisplayName("[CF] increment usage")
        void incrementUsage() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsedCount(5);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            couponService.incrementUsage(CODE, USER_ID);

            assertEquals(6, coupon.getUsedCount());
            verify(couponGateway).save(coupon);
            verify(couponUserUsageGateway).incrementUsage(COUPON_ID, USER_ID);
        }

        @Test
        @DisplayName("[CF] increment usage with null usedCount")
        void incrementUsageNullCount() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsedCount(null);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            couponService.incrementUsage(CODE, USER_ID);

            assertEquals(1, coupon.getUsedCount());
        }

        @Test
        @DisplayName("[CF] decrement usage")
        void decrementUsage() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsedCount(5);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            couponService.decrementUsage(CODE, USER_ID);

            assertEquals(4, coupon.getUsedCount());
            verify(couponGateway).save(coupon);
            verify(couponUserUsageGateway).decrementUsage(COUPON_ID, USER_ID);
        }

        @Test
        @DisplayName("[CF] increment usage without user - no user usage tracking")
        void incrementUsageWithoutUser() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsedCount(3);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            couponService.incrementUsage(CODE, null);

            assertEquals(4, coupon.getUsedCount());
            verify(couponUserUsageGateway, never()).incrementUsage(any(), any());
        }

        @Test
        @DisplayName("[CF] decrement usage without user - no user usage tracking")
        void decrementUsageWithoutUser() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsedCount(3);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            couponService.decrementUsage(CODE, null);

            assertEquals(2, coupon.getUsedCount());
            verify(couponUserUsageGateway, never()).decrementUsage(any(), any());
        }
    }

    @Nested
    @DisplayName("[FE] Domain Failures - Increment/Decrement Usage")
    class UsageOperationsDomainFailures {

        @Test
        @DisplayName("[FE] increment usage coupon not found - silent no-op")
	void incrementUsageCouponNotFound() {
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
		doNothing().when(affiliateCouponService).incrementUsage(eq(CODE), eq(USER_ID), any());

		couponService.incrementUsage(CODE, USER_ID);

            verify(couponGateway, never()).save(any());
            verify(couponUserUsageGateway, never()).incrementUsage(any(), any());
        }

        @Test
        @DisplayName("[FE] decrement usage coupon not found - silent no-op")
	void decrementUsageCouponNotFound() {
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
		doNothing().when(affiliateCouponService).decrementUsage(CODE, USER_ID);

		couponService.decrementUsage(CODE, USER_ID);

            verify(couponGateway, never()).save(any());
            verify(couponUserUsageGateway, never()).decrementUsage(any(), any());
        }
    }

    @Nested
    @DisplayName("[BC] Boundary - Increment/Decrement Usage")
    class UsageOperationsBoundary {

        @Test
        @DisplayName("[BC] decrement usage at zero - no change")
        void decrementUsageAtZero() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsedCount(0);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

            couponService.decrementUsage(CODE, USER_ID);

            assertEquals(0, coupon.getUsedCount());
            verify(couponGateway, never()).save(any());
        }

        @Test
        @DisplayName("[BC] decrement usage with null usedCount - no decrement")
        void decrementUsageNullCount() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsedCount(null);

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

            couponService.decrementUsage(CODE, USER_ID);

            assertNull(coupon.getUsedCount());
            verify(couponGateway, never()).save(any());
        }
    }

    /**
     * End-to-end of the per-user-limit lifecycle: a usageLimitPerUser=1 coupon
     * blocks the second attempt, but after the order is canceled/refunded
     * (decrementUsage) the same user must be able to redeem again.
     */
    @Nested
    @DisplayName("[CF] Per-user limit lifecycle (validate → increment → decrement → validate again)")
    class PerUserLimitLifecycle {

        @Test
        @DisplayName("[CF] usageLimitPerUser=1: blocks 2nd use and unblocks after decrement")
        void perUserLimitOne_BlocksSecondUse_UnblocksAfterDecrement() {
            Coupon coupon = Coupon.builder().id(COUPON_ID).code(CODE).type(Coupon.CouponType.FIXED)
                    .value(BigDecimal.TEN).active(true).usedCount(1).usageLimit(100).usageLimitPerUser(1)
                    .isPublic(true).build();
            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // Second attempt: user already redeemed once → rejected
            when(couponUserUsageGateway.getUsageCount(COUPON_ID, USER_ID)).thenReturn(1);
            CouponValidationResult blocked = couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100),
                    new ArrayList<>());
            assertFalse(blocked.valid(),
                    "segunda tentativa com usageLimitPerUser=1 deve ser invalida");
            assertEquals("Você atingiu o limite de uso deste cupom.", blocked.message());

            // Order is refunded → release the usage
            couponService.decrementUsage(CODE, USER_ID);
            verify(couponUserUsageGateway).decrementUsage(COUPON_ID, USER_ID);

            // After refund: getUsageCount drops to 0 → user can redeem again
            when(couponUserUsageGateway.getUsageCount(COUPON_ID, USER_ID)).thenReturn(0);
            CouponValidationResult retry = couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100),
                    new ArrayList<>());
            assertTrue(retry.valid(),
                    "apos decrementUsage o mesmo usuario deve poder usar o cupom novamente");
        }

        @Test
        @DisplayName("[CF] usageLimit=1 (global): increment esgota; decrement libera")
        void globalUsageLimitOne_IncrementExhausts_DecrementReleases() {
            Coupon coupon = Coupon.builder().id(COUPON_ID).code(CODE).type(Coupon.CouponType.FIXED)
                    .value(BigDecimal.TEN).active(true).usedCount(0).usageLimit(1).isPublic(true).build();
            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            // First use: increment to 1
            couponService.incrementUsage(CODE, USER_ID);
            assertEquals(1, coupon.getUsedCount());

            // Now the global cap is reached → any user is rejected
            CouponValidationResult capped = couponService.validate(CODE, OTHER_USER_ID, BigDecimal.valueOf(100),
                    new ArrayList<>());
            assertFalse(capped.valid(), "limite global atingido bloqueia qualquer usuario");
            assertEquals("Este cupom atingiu o limite de uso.", capped.message());

            // Refund decreases usedCount → the slot opens again
            couponService.decrementUsage(CODE, USER_ID);
            assertEquals(0, coupon.getUsedCount());

            CouponValidationResult afterRefund = couponService.validate(CODE, OTHER_USER_ID,
                    BigDecimal.valueOf(100), new ArrayList<>());
            assertTrue(afterRefund.valid(), "apos decrement, o slot global volta a estar disponivel");
        }
    }

    /**
     * Whitespace tolerance: pasted coupon codes commonly carry leading/trailing spaces
     * that JS .toUpperCase() does not strip. Lookups and saves must use the trimmed
     * form so the user sees "Cupom aplicado" instead of "Cupom não encontrado".
     */
    @Nested
    @DisplayName("[BC] Coupon code trim normalization")
    class CodeNormalization {

        @Test
        @DisplayName("[BC] validate(' CODE ') resolves to the stored 'CODE'")
        void validateTrimsLeadingAndTrailingWhitespace() {
            Coupon coupon = buildValidFixedCoupon();
            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

            CouponValidationResult result = couponService.validate("  " + CODE + "  ", USER_ID,
                    BigDecimal.valueOf(100), new ArrayList<>());

            assertTrue(result.valid(), "cupom com espacos extra na ponta deve ser encontrado apos trim");
            verify(couponGateway).findByCode(CODE);
        }

        @Test
        @DisplayName("[BC] validate('CODE\\n\\t') resolves through trim (newline/tab)")
        void validateTrimsNewlineAndTab() {
            Coupon coupon = buildValidFixedCoupon();
            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

            CouponValidationResult result = couponService.validate(CODE + "\n\t", USER_ID,
                    BigDecimal.valueOf(100), new ArrayList<>());

            assertTrue(result.valid(), "newline/tab residuais nao devem quebrar o lookup");
            verify(couponGateway).findByCode(CODE);
        }

        @Test
        @DisplayName("[BC] create(' CODE ') persists the trimmed code")
        void createTrimsCodeBeforeSave() {
            Coupon coupon = Coupon.builder().code("  " + CODE + "  ").type(CouponType.FIXED)
                    .value(BigDecimal.TEN).build();
            when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Coupon saved = couponService.create(coupon);

            assertEquals(CODE, saved.getCode(),
                    "create deve persistir o code trimmed para nao introduzir lixo no DB");
            verify(couponGateway).findByCode(CODE);
        }

        @Test
        @DisplayName("[BC] update normalizes details.code before applying changes")
        void updateTrimsCodeBeforeSave() {
            Coupon existing = buildValidFixedCoupon();
            existing.setCode("OLDCODE");
            Coupon details = Coupon.builder().code("  NEWCODE  ").type(CouponType.FIXED)
                    .value(BigDecimal.TEN).build();
            when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Coupon updated = couponService.update(COUPON_ID, details);

            assertEquals("NEWCODE", updated.getCode(),
                    "update deve aplicar o code ja trimmed na entidade existente");
        }

        @Test
        @DisplayName("[BC] incrementUsage uses the trimmed code for lookup")
        void incrementUsageTrimsCode() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsedCount(0);
            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            couponService.incrementUsage(CODE + " ", USER_ID);

            verify(couponGateway).findByCode(CODE);
            assertEquals(1, coupon.getUsedCount());
        }

        @Test
        @DisplayName("[BC] decrementUsage uses the trimmed code for lookup")
        void decrementUsageTrimsCode() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsedCount(3);
            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
            when(couponGateway.save(any())).thenAnswer(inv -> inv.getArgument(0));

            couponService.decrementUsage(" " + CODE, USER_ID);

            verify(couponGateway).findByCode(CODE);
            assertEquals(2, coupon.getUsedCount());
        }
    }

    @Nested
    @DisplayName("[CF] Happy Path - Find Operations")
    class FindOperationsHappyPath {

        @Test
        @DisplayName("[CF] findAll with pageable")
        void findAllWithPageable() {
            Pageable pageable = Pageable.ofSize(10);
            Page<Coupon> expectedPage = new PageImpl<>(List.of(buildValidFixedCoupon()));

            when(couponGateway.findAll(pageable)).thenReturn(expectedPage);

            Page<Coupon> result = couponService.getAll(pageable);

            assertNotNull(result);
            assertEquals(1, result.getTotalElements());
            verify(couponGateway).findAll(pageable);
        }

        @Test
        @DisplayName("[CF] findById returns coupon")
        void findByIdReturns() {
            Coupon coupon = buildValidFixedCoupon();

            when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(coupon));

            Optional<Coupon> result = couponService.findById(COUPON_ID);

            assertTrue(result.isPresent());
            assertEquals(COUPON_ID, result.get().getId());
        }

        @Test
        @DisplayName("[CF] findById returns empty")
        void findByIdReturnsEmpty() {
            when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.empty());

            Optional<Coupon> result = couponService.findById(COUPON_ID);

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("[CF] findByCode returns coupon")
        void findByCodeReturns() {
            Coupon coupon = buildValidFixedCoupon();

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

            Optional<Coupon> result = couponService.findByCode(CODE);

            assertTrue(result.isPresent());
            assertEquals(CODE, result.get().getCode());
        }

        @Test
        @DisplayName("[CF] getMyCoupons returns page")
        void getMyCouponsReturns() {
            Pageable pageable = Pageable.ofSize(10);
            Page<Coupon> expectedPage = new PageImpl<>(List.of(buildValidFixedCoupon()));

            when(couponGateway.findMyCoupons(USER_ID, pageable)).thenReturn(expectedPage);

            Page<Coupon> result = couponService.getMyCoupons(USER_ID, pageable);

            assertNotNull(result);
            assertEquals(1, result.getTotalElements());
        }

        @Test
        @DisplayName("[CF] getMyCoupons drops a coupon already redeemed by the user up to usageLimitPerUser")
        void getMyCouponsDropsAlreadyRedeemed() {
            Pageable pageable = Pageable.ofSize(10);
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsageLimitPerUser(1);
            when(couponGateway.findMyCoupons(USER_ID, pageable))
                    .thenReturn(new PageImpl<>(List.of(coupon), pageable, 1));
            when(couponUserUsageGateway.getUsageCount(coupon.getId(), USER_ID)).thenReturn(1);

            Page<Coupon> result = couponService.getMyCoupons(USER_ID, pageable);

            assertEquals(0, result.getTotalElements(),
                    "cupom que o usuario ja usou no limite deve sumir da pagina de beneficios");
        }

        @Test
        @DisplayName("[CF] getMyCoupons keeps a coupon the user has not yet redeemed")
        void getMyCouponsKeepsFresh() {
            Pageable pageable = Pageable.ofSize(10);
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsageLimitPerUser(1);
            when(couponGateway.findMyCoupons(USER_ID, pageable))
                    .thenReturn(new PageImpl<>(List.of(coupon), pageable, 1));
            when(couponUserUsageGateway.getUsageCount(coupon.getId(), USER_ID)).thenReturn(0);

            Page<Coupon> result = couponService.getMyCoupons(USER_ID, pageable);

            assertEquals(1, result.getTotalElements(),
                    "cupom ainda nao usado pelo usuario continua disponivel");
        }

        @Test
        @DisplayName("[CF] getMyCoupons drops expired coupon")
        void getMyCouponsDropsExpired() {
            Pageable pageable = Pageable.ofSize(10);
            Coupon coupon = buildValidFixedCoupon();
            coupon.setEndDate(LocalDateTime.now().minusDays(1));
            when(couponGateway.findMyCoupons(USER_ID, pageable))
                    .thenReturn(new PageImpl<>(List.of(coupon), pageable, 1));

            Page<Coupon> result = couponService.getMyCoupons(USER_ID, pageable);

            assertEquals(0, result.getTotalElements(),
                    "cupom expirado nao deve aparecer na pagina");
        }

        @Test
        @DisplayName("[CF] getMyCoupons drops globally exhausted coupon (usedCount >= usageLimit)")
        void getMyCouponsDropsGloballyExhausted() {
            Pageable pageable = Pageable.ofSize(10);
            Coupon coupon = buildValidFixedCoupon();
            coupon.setUsageLimit(10);
            coupon.setUsedCount(10);
            when(couponGateway.findMyCoupons(USER_ID, pageable))
                    .thenReturn(new PageImpl<>(List.of(coupon), pageable, 1));

            Page<Coupon> result = couponService.getMyCoupons(USER_ID, pageable);

            assertEquals(0, result.getTotalElements(),
                    "cupom com limite global esgotado nao deve aparecer");
        }

        @Test
        @DisplayName("[CF] getMyCoupons drops coupon owned by the user (anti self-purchase)")
        void getMyCouponsDropsOwnCoupon() {
            Pageable pageable = Pageable.ofSize(10);
            Coupon coupon = buildValidFixedCoupon();
            coupon.setOwnerId(USER_ID);
            when(couponGateway.findMyCoupons(USER_ID, pageable))
                    .thenReturn(new PageImpl<>(List.of(coupon), pageable, 1));

            Page<Coupon> result = couponService.getMyCoupons(USER_ID, pageable);

            assertEquals(0, result.getTotalElements(),
                    "criadores nao podem usar o proprio cupom — não deve aparecer");
        }
    }

    @Nested
    @DisplayName("[SD] Security Data - Find Operations")
    class FindOperationsSecurityData {

        @Test
        @DisplayName("[SD] findAll does not expose sensitive data beyond coupon fields")
        void findAllDataExposure() {
            Pageable pageable = Pageable.ofSize(10);
            Coupon coupon = buildValidFixedCoupon();
            Page<Coupon> expectedPage = new PageImpl<>(List.of(coupon));

            when(couponGateway.findAll(pageable)).thenReturn(expectedPage);

            Page<Coupon> result = couponService.getAll(pageable);

            assertNotNull(result);
            Coupon returned = result.getContent().get(0);
            assertEquals(COUPON_ID, returned.getId());
            assertEquals(CODE, returned.getCode());
            assertEquals(OTHER_USER_ID, returned.getOwnerId());
        }

        @Test
        @DisplayName("[SD] findById does not leak internal gateway details")
        void findByIdNoInternalLeak() {
            Coupon coupon = buildValidFixedCoupon();

            when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(coupon));

            Optional<Coupon> result = couponService.findById(COUPON_ID);

            assertTrue(result.isPresent());
            assertSame(coupon, result.get());
            verify(couponGateway).findById(COUPON_ID);
            verifyNoMoreInteractions(couponGateway);
        }
    }

    @Nested
    @DisplayName("[SD] Security Data - Delete")
    class DeleteSecurityData {

        @Test
        @DisplayName("[SD] delete verifies existence before deletion - no bypass")
        void deleteVerifiesExistence() {
            when(couponGateway.existsById(COUPON_ID)).thenReturn(true);

            couponService.delete(COUPON_ID);

            verify(couponGateway).existsById(COUPON_ID);
            verify(couponGateway).deleteById(COUPON_ID);
        }

        @Test
        @DisplayName("[SD] delete non-existent does not call deleteById")
        void deleteNonExistentNoDeleteCall() {
            when(couponGateway.existsById(COUPON_ID)).thenReturn(false);

            assertThrows(NotFoundException.class, () -> couponService.delete(COUPON_ID));
            verify(couponGateway, never()).deleteById(any());
        }
    }

    @Nested
    @DisplayName("[SD] Security Data - Validate")
    class ValidateSecurityData {

        @Test
        @DisplayName("[SD] validate does not return coupon data on failure")
        void validateFailureNoCouponData() {
            Coupon coupon = buildValidFixedCoupon();
            coupon.setEndDate(LocalDateTime.now().minusDays(1));

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

            CouponValidationResult result = couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100), null);

            assertFalse(result.valid());
            assertNull(result.coupon());
            assertEquals(BigDecimal.ZERO, result.discountAmount());
        }

    @Test
    @DisplayName("[SD] validate returns coupon only on success")
    void validateSuccessReturnsCouponData() {
        Coupon coupon = buildValidFixedCoupon();

        when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

        CouponValidationResult result = couponService.validate(CODE, THIRD_USER_ID, BigDecimal.valueOf(100), null);

        assertTrue(result.valid());
        assertNotNull(result.coupon());
        assertEquals(COUPON_ID, result.coupon().getId());
    }
    }

    @Nested
    @DisplayName("[T] Discount Cap - Parameterized DDT")
    class DiscountCapDDT {

        /**
         * Test data for discount cap validation scenarios.
         * @param displayName   human-readable test name
         * @param category      DDT category (CF, BC, FE, SI, SA, SD)
         * @param type          coupon type (FIXED or PERCENTAGE)
         * @param value         coupon value (amount in BRL or percentage)
         * @param cartTotal     the product subtotal (before shipping)
         * @param paymentMethod the payment method ("pix", "card", null)
         * @param expectedValid whether the coupon should pass cap validation
         * @param expectedMsg   expected error message substring (null if valid)
         */
        record DiscountCapTestData(
                String displayName,
                String category,
                CouponType type,
                BigDecimal value,
                BigDecimal cartTotal,
                String paymentMethod,
                boolean expectedValid,
                String expectedMsg
        ) {}

        static Stream<Arguments> discountCapScenarios() {
            return Stream.of(
                // [CF] FIXED R$10 on subtotal R$100 → 10% — well under both caps
                Arguments.of(new DiscountCapTestData(
                        "[CF] FIXED R$10 on R$100 — within 25% cap (non-PIX)",
                        "CF", CouponType.FIXED, BigDecimal.TEN, BigDecimal.valueOf(100),
                        null, true, null
                )),
                // [CF] PERCENTAGE 20% on R$100 → R$20 — within 25% cap (non-PIX)
                Arguments.of(new DiscountCapTestData(
                        "[CF] PERCENTAGE 20% on R$100 — within 25% cap (non-PIX)",
                        "CF", CouponType.PERCENTAGE, BigDecimal.valueOf(20), BigDecimal.valueOf(100),
                        null, true, null
                )),
                // [CF] PERCENTAGE 25% on R$100 → R$25 — exactly at 25% cap (non-PIX)
                Arguments.of(new DiscountCapTestData(
                        "[CF] PERCENTAGE 25% on R$100 — at 25% boundary (non-PIX)",
                        "CF", CouponType.PERCENTAGE, BigDecimal.valueOf(25), BigDecimal.valueOf(100),
                        null, true, null
                )),
                // [CF] FIXED R$10 on R$100 with PIX → 10% — well under 28.75% cap
                Arguments.of(new DiscountCapTestData(
                        "[CF] FIXED R$10 on R$100 with PIX — within 28.75% cap",
                        "CF", CouponType.FIXED, BigDecimal.TEN, BigDecimal.valueOf(100),
                        "pix", true, null
                )),
                // [CF] FIXED R$28 on R$100 with PIX → 28% — within 28.75% cap
                Arguments.of(new DiscountCapTestData(
                        "[CF] FIXED R$28 on R$100 with PIX — within 28.75% cap",
                        "CF", CouponType.FIXED, BigDecimal.valueOf(28), BigDecimal.valueOf(100),
                        "pix", true, null
                )),
                // [CF] FIXED R$28.75 on R$100 with PIX → exactly at 28.75% cap
                Arguments.of(new DiscountCapTestData(
                        "[CF] FIXED R$28.75 on R$100 with PIX — at 28.75% boundary",
                        "CF", CouponType.FIXED, BigDecimal.valueOf(28.75), BigDecimal.valueOf(100),
                        "pix", true, null
                )),
                // [BC] FIXED R$26 on R$100 → 26% — exceeds 25% cap (non-PIX)
                Arguments.of(new DiscountCapTestData(
                        "[BC] FIXED R$26 on R$100 — exceeds 25% cap (non-PIX)",
                        "BC", CouponType.FIXED, BigDecimal.valueOf(26), BigDecimal.valueOf(100),
                        null, false, "25%"
                )),
                // [BC] FIXED R$30 on R$100 → 30% — exceeds both caps
                Arguments.of(new DiscountCapTestData(
                        "[BC] FIXED R$30 on R$100 — exceeds 25% cap (non-PIX)",
                        "BC", CouponType.FIXED, BigDecimal.valueOf(30), BigDecimal.valueOf(100),
                        null, false, "25%"
                )),
                // [BC] FIXED R$30 on R$100 with PIX → 30% — exceeds 28.75% cap
                Arguments.of(new DiscountCapTestData(
                        "[BC] FIXED R$30 on R$100 with PIX — exceeds 28.75% cap",
                        "BC", CouponType.FIXED, BigDecimal.valueOf(30), BigDecimal.valueOf(100),
                        "pix", false, "28,75%"
                )),
                // [BC] FIXED R$29 on R$100 with PIX → 29% — exceeds 28.75% cap
                Arguments.of(new DiscountCapTestData(
                        "[BC] FIXED R$29 on R$100 with PIX — exceeds 28.75% cap",
                        "BC", CouponType.FIXED, BigDecimal.valueOf(29), BigDecimal.valueOf(100),
                        "pix", false, "28,75%"
                )),
                // [FE] FRETE15 replay: FIXED R$5 on subtotal R$5 — 100% exceeds cap
                Arguments.of(new DiscountCapTestData(
                        "[FE] FRETE15 replay: FIXED R$5 on R$5 subtotal — 100% exceeds 25%",
                        "FE", CouponType.FIXED, BigDecimal.valueOf(5), BigDecimal.valueOf(5),
                        null, false, "25%"
                )),
                // [FE] FRETE15 replay with PIX: FIXED R$5 on R$5 — 100% exceeds 28.75%
                Arguments.of(new DiscountCapTestData(
                        "[FE] FRETE15 replay with PIX: FIXED R$5 on R$5 — 100% exceeds 28,75%",
                        "FE", CouponType.FIXED, BigDecimal.valueOf(5), BigDecimal.valueOf(5),
                        "pix", false, "28,75%"
                )),
                // [SI] payment method case insensitive: "PIX" uppercase still applies 28.75%
                Arguments.of(new DiscountCapTestData(
                        "[SI] payment method case insensitive — PIX uppercase",
                        "SI", CouponType.FIXED, BigDecimal.valueOf(29), BigDecimal.valueOf(100),
                        "PIX", false, "28,75%"
                )),
                // [SA] FIXED R$26 on R$100 with "card" → 26% — exceeds 25% non-PIX cap
                Arguments.of(new DiscountCapTestData(
                        "[SA] FIXED R$26 on R$100 with card — exceeds 25% non-PIX cap",
                        "SA", CouponType.FIXED, BigDecimal.valueOf(26), BigDecimal.valueOf(100),
                        "card", false, "25%"
                ))
            );
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("discountCapScenarios")
        void discountCapDDT(DiscountCapTestData data) {
            UUID discountCapUserId = THIRD_USER_ID;

            Coupon coupon = Coupon.builder()
                    .id(COUPON_ID)
                    .code(CODE)
                    .type(data.type())
                    .value(data.value())
                    .active(true)
                    .endDate(LocalDateTime.now().plusDays(30))
                    .usageLimit(100)
                    .usedCount(0)
                    .isPublic(true)
                    .ownerId(OTHER_USER_ID)
                    .usageLimitPerUser(null)
                    .minPurchaseValue(null)
                    .validProductIds(new ArrayList<>())
                    .requiresSubscription(false)
                    .build();

            when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

            CouponValidationResult result = couponService.validate(
                    CODE, discountCapUserId, data.cartTotal(), new ArrayList<>(), data.paymentMethod());

            assertEquals(data.expectedValid(), result.valid());
            if (!data.expectedValid() && data.expectedMsg() != null) {
                assertFalse(result.message() == null || result.message().isEmpty());
                assertTrue(result.message().contains(data.expectedMsg()),
                        "Expected message to contain '" + data.expectedMsg() + "' but was: " + result.message());
            }
        }
    }
}
