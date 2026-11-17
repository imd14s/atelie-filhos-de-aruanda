package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
 * DDT Tests for the unlimited total usage limit of coupons.
 *
 * <p>"Ilimitado" is represented by a {@code null} usage limit: the coupon has no
 * global cap on redemptions, while the per-user limit keeps working.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CouponUnlimitedLimitDDTTest {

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
	private static final UUID USER_ID = UUID.randomUUID();
	private static final String CODE = "ILIMITADO10";

	private Coupon buildCoupon(Integer usageLimit, Integer usedCount) {
		return Coupon.builder().id(COUPON_ID).code(CODE).type(CouponType.PERCENTAGE).value(BigDecimal.TEN).active(true)
				.endDate(LocalDateTime.now().plusDays(30)).usageLimit(usageLimit).usedCount(usedCount).isPublic(true)
				.ownerId(null).usageLimitPerUser(1).minPurchaseValue(BigDecimal.ZERO)
				.validProductIds(new ArrayList<>()).requiresSubscription(false).build();
	}

	@Test
	@DisplayName("[CF] Cupom ilimitado continua valido mesmo com muitos usos registrados")
	void unlimitedCouponRemainsValid() {
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(buildCoupon(null, 9999)));

		CouponValidationResult result = couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100),
				List.of(), "pix");

		assertTrue(result.valid(), "Cupom ilimitado nunca deve falhar por limite global de usos");
	}

	@Test
	@DisplayName("[CF] Cupom com limite definido continua bloqueando ao atingir a cota")
	void limitedCouponIsBlockedWhenExhausted() {
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(buildCoupon(10, 10)));

		CouponValidationResult result = couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100), List.of(),
				"pix");

		assertFalse(result.valid());
		assertEquals("Este cupom atingiu o limite de uso.", result.message());
	}

	@Test
	@DisplayName("[CF] create preserva o limite total nulo (ilimitado)")
	void createKeepsNullUsageLimit() {
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
		when(couponGateway.save(any(Coupon.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Coupon coupon = Coupon.builder().code(CODE).type(CouponType.PERCENTAGE).value(BigDecimal.TEN).usageLimit(null)
				.build();
		Coupon saved = couponService.create(coupon);

		assertNull(saved.getUsageLimit());
	}

	@Test
	@DisplayName("[CF] update preserva o limite total nulo (ilimitado)")
	void updateKeepsNullUsageLimit() {
		Coupon existing = buildCoupon(50, 3);
		when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));
		when(couponGateway.save(any(Coupon.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Coupon details = Coupon.builder().code(CODE).type(CouponType.PERCENTAGE).value(BigDecimal.TEN).usageLimit(null)
				.build();
		Coupon saved = couponService.update(COUPON_ID, details);

		assertNull(saved.getUsageLimit());
		ArgumentCaptor<Coupon> captor = ArgumentCaptor.forClass(Coupon.class);
		org.mockito.Mockito.verify(couponGateway).save(captor.capture());
		assertNull(captor.getValue().getUsageLimit());
	}
}
