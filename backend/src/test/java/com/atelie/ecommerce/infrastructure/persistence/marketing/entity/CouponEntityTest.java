package com.atelie.ecommerce.infrastructure.persistence.marketing.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the JPA lifecycle defaults applied by {@link CouponEntity#onCreate()}.
 * These defaults are load-bearing for the business rule "1 uso por conta": when an admin
 * creates a coupon without specifying usageLimitPerUser, the entity must force the value
 * to 1 so the per-user check in CouponService.validateRegularCoupon actually fires.
 */
class CouponEntityTest {

	private void invokeOnCreate(CouponEntity entity) {
		try {
			Method onCreate = CouponEntity.class.getDeclaredMethod("onCreate");
			onCreate.setAccessible(true);
			onCreate.invoke(entity);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException("onCreate() não pôde ser invocado", exception);
		}
	}

	@Test
	@DisplayName("onCreate força usageLimitPerUser=1 quando o admin não informa o campo")
	void onCreate_setsUsageLimitPerUserToOneByDefault() {
		CouponEntity entity = CouponEntity.builder().id(java.util.UUID.randomUUID()).code("BEMVINDO")
				.type(com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType.PERCENTAGE)
				.value(new BigDecimal("10")).build();

		assertEquals(null, entity.getUsageLimitPerUser(), "antes do onCreate o campo permanece nulo");

		invokeOnCreate(entity);

		assertEquals(1, entity.getUsageLimitPerUser(),
				"default automático deve ser 1 — caso o admin não informe, vira 'uma vez por conta'");
	}

	@Test
	@DisplayName("onCreate preserva usageLimitPerUser explícito quando setado pelo admin")
	void onCreate_preservesExplicitUsageLimitPerUser() {
		CouponEntity entity = CouponEntity.builder().id(java.util.UUID.randomUUID()).code("MULTI5")
				.type(com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType.PERCENTAGE)
				.value(new BigDecimal("10")).usageLimitPerUser(5).build();

		invokeOnCreate(entity);

		assertEquals(5, entity.getUsageLimitPerUser(),
				"valor explícito do admin não pode ser sobrescrito pelo default");
	}

	@Test
	@DisplayName("onCreate aplica defaults completos (createdAt, updatedAt, active, usedCount, minPurchaseValue)")
	void onCreate_appliesAllBootstrapDefaults() {
		CouponEntity entity = CouponEntity.builder().id(java.util.UUID.randomUUID()).code("NEW")
				.type(com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType.FIXED)
				.value(new BigDecimal("5")).build();

		invokeOnCreate(entity);

		assertNotNull(entity.getCreatedAt(), "createdAt deve ser preenchido no onCreate");
		assertNotNull(entity.getUpdatedAt(), "updatedAt deve ser preenchido no onCreate");
		assertTrue(entity.getActive(), "active deve default true");
		assertEquals(0, entity.getUsedCount(), "usedCount deve default 0");
		assertEquals(BigDecimal.ZERO, entity.getMinPurchaseValue(), "minPurchaseValue deve default 0");
	}

	@Test
	@DisplayName("onCreate preserva createdAt quando já informado")
	void onCreate_preservesExplicitCreatedAt() {
		LocalDateTime explicitCreatedAt = LocalDateTime.of(2025, 1, 1, 12, 0);
		CouponEntity entity = CouponEntity.builder().id(java.util.UUID.randomUUID()).code("EXPLICIT")
				.type(com.atelie.ecommerce.domain.marketing.model.Coupon.CouponType.FIXED)
				.value(new BigDecimal("5")).createdAt(explicitCreatedAt).build();

		invokeOnCreate(entity);

		assertEquals(explicitCreatedAt, entity.getCreatedAt(),
				"createdAt explícito não deve ser sobrescrito pelo default");
	}
}
