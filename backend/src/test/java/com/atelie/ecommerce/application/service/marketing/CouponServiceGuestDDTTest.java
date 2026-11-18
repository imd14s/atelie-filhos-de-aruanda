package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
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

import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;
import com.atelie.ecommerce.domain.marketing.gateway.CouponUserUsageGateway;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.subscription.service.SubscriptionValidationService;

/**
 * DDT — coupon rules for GUEST checkouts (accountless purchases).
 *
 * Identity model: a guest is identified by the e-mail typed at checkout. The
 * per-user limit ("usage limit per user", usually 1x) is enforced BY E-MAIL,
 * matching the account behavior. Exclusive/affiliate coupons still require an
 * account. Duplicate guest purchases with the same e-mail are legal (multiple
 * orders) and never produce an error — only the coupon limit may politely
 * reject the SECOND use of a limited coupon.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CouponServiceGuestDDTTest {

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

    @InjectMocks
    private CouponService couponService;

    private static final UUID COUPON_ID = UUID.randomUUID();
    private static final UUID OWNER_ID = UUID.randomUUID();
    private static final String GUEST_EMAIL = "guest@aruanda.com";
    private static final String CODE = "PUBLIC10";

    /** Builds a public, active, non-expired coupon with the given limits. */
    private Coupon buildCoupon(CouponType type, BigDecimal value, Integer globalLimit, Integer perUserLimit,
            Boolean isPublic, UUID ownerId) {
        return Coupon.builder()
                .id(COUPON_ID)
                .code(CODE)
                .type(type)
                .value(value)
                .active(true)
                .isPublic(isPublic)
                .ownerId(ownerId)
                .usageLimit(globalLimit)
                .usageLimitPerUser(perUserLimit)
                .usedCount(0)
                .build();
    }

    /** Mocks the gateway lookup so validate() hits the regular coupon branch. */
    private void givenCoupon(Coupon coupon) {
        when(couponGateway.findByCode(eq(CODE))).thenReturn(Optional.of(coupon));
    }

    // ============================ C10 — per-user limit by e-mail ============================

    @ParameterizedTest(name = "{0}")
    @MethodSource("perUserLimitScenarios")
    @DisplayName("[C10] Limite por usuário é aplicado por e-mail para visitante")
    void validate_GuestPerUserLimit_EnforcedByEmail(String description, Integer perUserLimit, int usageCount,
            boolean expectedValid) {
        Coupon coupon = buildCoupon(CouponType.PERCENTAGE, new BigDecimal("10"), null, perUserLimit, true, null);
        givenCoupon(coupon);
        when(couponUserUsageGateway.getUsageCount(eq(COUPON_ID), isNull(), eq(GUEST_EMAIL))).thenReturn(usageCount);

        CouponValidationResult result = couponService.validate(CODE, null, GUEST_EMAIL,
                new BigDecimal("100.00"), List.of(), "pix");

        assertEquals(expectedValid, result.valid(), description);
        if (!expectedValid) {
            assertEquals("Você atingiu o limite de uso deste cupom.", result.message());
        }
    }

    private static Stream<Arguments> perUserLimitScenarios() {
        return Stream.of(
                // first use of a 1x-per-user coupon: allowed
                Arguments.of("primeiro uso de cupom 1x é permitido", 1, 0, true),
                // second attempt of the same e-mail on a 1x coupon: politely rejected
                Arguments.of("segundo uso de cupom 1x com o mesmo e-mail é negado", 1, 1, false),
                // limit 2x: second use still allowed
                Arguments.of("segundo uso de cupom 2x ainda é permitido", 2, 1, true));
    }

    @Test
    @DisplayName("[C10b] Uso anterior com o MESMO e-mail por uma conta também bloqueia o visitante")
    void validate_GuestBlockedByAccountUsageWithSameEmail() {
        Coupon coupon = buildCoupon(CouponType.PERCENTAGE, new BigDecimal("10"), null, 1, true, null);
        givenCoupon(coupon);
        // an account (logged) already redeemed it with this checkout e-mail
        when(couponUserUsageGateway.getUsageCount(eq(COUPON_ID), isNull(), eq(GUEST_EMAIL))).thenReturn(1);

        CouponValidationResult result = couponService.validate(CODE, null, GUEST_EMAIL,
                new BigDecimal("100.00"), List.of(), "card");

        assertFalse(result.valid());
        assertEquals("Você atingiu o limite de uso deste cupom.", result.message());
    }

    @Test
    @DisplayName("[C10c] Conta logada também é bloqueada por uso de guest com o mesmo e-mail")
    void validate_LoggedUserBlockedByGuestUsageWithSameEmail() {
        UUID loggedUserId = UUID.randomUUID();
        Coupon coupon = buildCoupon(CouponType.PERCENTAGE, new BigDecimal("10"), null, 1, true, null);
        givenCoupon(coupon);
        when(couponUserUsageGateway.getUsageCount(eq(COUPON_ID), eq(loggedUserId), eq(GUEST_EMAIL))).thenReturn(1);

        CouponValidationResult result = couponService.validate(CODE, loggedUserId, GUEST_EMAIL,
                new BigDecimal("100.00"), List.of(), "card");

        assertFalse(result.valid());
        assertEquals("Você atingiu o limite de uso deste cupom.", result.message());
    }

    // ============================ C11 — exclusive coupon never crashes ============================

    @ParameterizedTest(name = "{0}")
    @MethodSource("exclusiveCouponScenarios")
    @DisplayName("[C11] Cupom exclusivo é negado educadamente para visitante (sem NPE/500)")
    void validate_GuestExclusiveCoupon_PolitelyRejectedWithoutCrash(String description, Boolean isPublic, UUID ownerId) {
        Coupon coupon = buildCoupon(CouponType.PERCENTAGE, new BigDecimal("10"), null, null, isPublic, ownerId);
        givenCoupon(coupon);

        CouponValidationResult result = couponService.validate(CODE, null, GUEST_EMAIL,
                new BigDecimal("100.00"), List.of(), "pix");

        assertFalse(result.valid(), description);
        assertEquals("Este cupom é exclusivo.", result.message());
        verifyNoInteractions(couponUserUsageGateway);
    }

    private static Stream<Arguments> exclusiveCouponScenarios() {
        return Stream.of(
                // exclusive coupon with owner: guest is not the owner
                Arguments.of("cupom exclusivo com dono é negado para visitante", Boolean.FALSE, OWNER_ID),
                // inconsistent data: exclusive coupon without owner must not crash either
                Arguments.of("cupom exclusivo sem dono é negado para visitante", Boolean.FALSE, null));
    }

    // ============================ C12 — global limit still covers guests ============================

    @Test
    @DisplayName("[C12] Limite GLOBAL esgotado nega o cupom para visitante")
    void validate_GuestGlobalLimitExhausted_Rejected() {
        Coupon coupon = buildCoupon(CouponType.PERCENTAGE, new BigDecimal("10"), 100, null, true, null);
        coupon.setUsedCount(100);
        givenCoupon(coupon);

        CouponValidationResult result = couponService.validate(CODE, null, GUEST_EMAIL,
                new BigDecimal("100.00"), List.of(), "pix");

        assertFalse(result.valid());
        assertEquals("Este cupom atingiu o limite de uso.", result.message());
    }

    // ============================ increment with e-mail ============================

    @Test
    @DisplayName("[C13a] Aprovação de pedido guest registra o uso do cupom POR E-MAIL")
    void incrementUsage_GuestOrder_RecordsUsageByEmail() {
        Coupon coupon = buildCoupon(CouponType.PERCENTAGE, new BigDecimal("10"), null, null, true, null);
        when(couponGateway.findByCode(eq(CODE))).thenReturn(Optional.of(coupon));
        UUID orderId = UUID.randomUUID();

        couponService.incrementUsage(CODE, null, orderId, GUEST_EMAIL);

        // global counter always increments — even for guests
        assertEquals(1, coupon.getUsedCount());
        // guest usage row is stored with the checkout e-mail (no userId)
        verify(couponUserUsageGateway).incrementUsage(eq(COUPON_ID), isNull(), eq(orderId), eq(GUEST_EMAIL));
    }

    @Test
    @DisplayName("[C13b] Aprovação de pedido logado grava userId E o e-mail informado")
    void incrementUsage_LoggedOrder_RecordsUserAndEmail() {
        Coupon coupon = buildCoupon(CouponType.PERCENTAGE, new BigDecimal("10"), null, null, true, null);
        when(couponGateway.findByCode(eq(CODE))).thenReturn(Optional.of(coupon));
        UUID userId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        couponService.incrementUsage(CODE, userId, orderId, GUEST_EMAIL);

        verify(couponUserUsageGateway).incrementUsage(eq(COUPON_ID), eq(userId), eq(orderId), eq(GUEST_EMAIL));
    }

    @Test
    @DisplayName("[C13c] Cancelamento/refund libera o uso registrado por e-mail (guest)")
    void decrementUsage_GuestOrder_ReleasesEmailUsage() {
        Coupon coupon = buildCoupon(CouponType.PERCENTAGE, new BigDecimal("10"), null, null, true, null);
        coupon.setUsedCount(1);
        when(couponGateway.findByCode(eq(CODE))).thenReturn(Optional.of(coupon));

        couponService.decrementUsage(CODE, null, GUEST_EMAIL);

        assertEquals(0, coupon.getUsedCount());
        verify(couponUserUsageGateway).decrementUsage(eq(COUPON_ID), isNull(), eq(GUEST_EMAIL));
    }

    // ============================ C14 — legacy 3-arg overload keeps compiling ============================

    @Test
    @DisplayName("[C14] Assinatura legada (sem e-mail) continua funcionando para contas")
    void validate_LegacySignatureWithoutEmail_StillWorks() {
        Coupon coupon = buildCoupon(CouponType.PERCENTAGE, new BigDecimal("10"), null, 1, true, null);
        givenCoupon(coupon);
        UUID loggedUserId = UUID.randomUUID();
        when(couponUserUsageGateway.getUsageCount(eq(COUPON_ID), eq(loggedUserId))).thenReturn(0);

        CouponValidationResult result = couponService.validate(CODE, loggedUserId,
                new BigDecimal("100.00"), List.of());

        assertTrue(result.valid());
    }
}
