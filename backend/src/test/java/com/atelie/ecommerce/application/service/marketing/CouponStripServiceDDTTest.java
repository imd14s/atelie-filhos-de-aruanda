package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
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

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;
import com.atelie.ecommerce.domain.marketing.gateway.CouponStripGateway;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.CouponStrip;

/**
 * DDT Tests for {@link CouponStripService} - faixa de cupom da loja.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CouponStripServiceDDTTest {

	@Mock
	private CouponStripGateway couponStripGateway;

	@Mock
	private CouponGateway couponGateway;

	@InjectMocks
	private CouponStripService couponStripService;

	private static final UUID COUPON_ID = UUID.randomUUID();

	private Coupon buildCoupon() {
		return Coupon.builder().id(COUPON_ID).code("FAIXA10").type(Coupon.CouponType.PERCENTAGE)
				.value(new java.math.BigDecimal("10")).active(true).build();
	}

	@Nested
	@DisplayName("[CF] Happy Path - faixa de cupom")
	class HappyPath {

		@Test
		@DisplayName("[CF] Sem configuracao gravada devolve faixa desligada e sem cupom")
		void getStripWithoutConfiguration() {
			when(couponStripGateway.findFirst()).thenReturn(Optional.empty());

			CouponStrip couponStrip = couponStripService.getStrip();

			assertFalse(Boolean.TRUE.equals(couponStrip.getEnabled()));
			assertNull(couponStrip.getCouponId());
		}

		@Test
		@DisplayName("[CF] Faixa desligada nao expoe cupom, mesmo com cupom selecionado")
		void findStripCouponWhenDisabled() {
			when(couponStripGateway.findFirst()).thenReturn(Optional.of(CouponStrip.create(false, COUPON_ID)));

			assertTrue(couponStripService.findStripCoupon().isEmpty());
			verify(couponGateway, never()).findById(any());
		}

		@Test
		@DisplayName("[CF] Faixa ligada sem cupom selecionado nao expoe cupom")
		void findStripCouponWithoutSelection() {
			when(couponStripGateway.findFirst()).thenReturn(Optional.of(CouponStrip.create(true, null)));

			assertTrue(couponStripService.findStripCoupon().isEmpty());
		}

		@Test
		@DisplayName("[CF] Faixa ligada com cupom selecionado expoe o cupom")
		void findStripCouponWithSelection() {
			when(couponStripGateway.findFirst()).thenReturn(Optional.of(CouponStrip.create(true, COUPON_ID)));
			when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(buildCoupon()));

			Optional<Coupon> found = couponStripService.findStripCoupon();

			assertTrue(found.isPresent());
			assertEquals(COUPON_ID, found.get().getId());
		}

		@Test
		@DisplayName("[CF] updateStrip grava a faixa com o cupom selecionado")
		void updateStripWithCoupon() {
			when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(buildCoupon()));
			when(couponStripGateway.save(any(CouponStrip.class))).thenAnswer(invocation -> invocation.getArgument(0));

			CouponStrip updated = couponStripService.updateStrip(true, COUPON_ID);

			assertTrue(Boolean.TRUE.equals(updated.getEnabled()));
			assertEquals(COUPON_ID, updated.getCouponId());
			verify(couponStripGateway).deleteAll();
		}

		@Test
		@DisplayName("[CF] updateStrip liga a faixa sem cupom selecionado")
		void updateStripEnabledWithoutCoupon() {
			when(couponStripGateway.save(any(CouponStrip.class))).thenAnswer(invocation -> invocation.getArgument(0));

			CouponStrip updated = couponStripService.updateStrip(true, null);

			assertTrue(Boolean.TRUE.equals(updated.getEnabled()));
			assertNull(updated.getCouponId());
		}
	}

	@Nested
	@DisplayName("[FE] Falha de Entrada - faixa de cupom")
	class FailureCases {

		@Test
		@DisplayName("[FE] Cupom inexistente devolve 404 e nao grava a faixa")
		void updateStripWithUnknownCoupon() {
			when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.empty());

			assertThrows(NotFoundException.class, () -> couponStripService.updateStrip(true, COUPON_ID));

			verify(couponStripGateway, never()).deleteAll();
			verify(couponStripGateway, never()).save(any(CouponStrip.class));
		}

		@Test
		@DisplayName("[FE] Desligar a faixa limpa a selecao do cupom")
		void updateStripDisabledClearsSelection() {
			when(couponStripGateway.save(any(CouponStrip.class))).thenAnswer(invocation -> invocation.getArgument(0));

			CouponStrip updated = couponStripService.updateStrip(false, COUPON_ID);

			assertFalse(Boolean.TRUE.equals(updated.getEnabled()));
			assertNull(updated.getCouponId());
			verify(couponGateway, never()).findById(any());
		}
	}

	static Stream<Arguments> stripStateScenarios() {
		return Stream.of(
				Arguments.of("[BC] Faixa gravada sem cupom", true, null, true, false),
				Arguments.of("[BC] Faixa gravada com cupom", true, COUPON_ID, true, true),
				Arguments.of("[BC] Faixa desligada", false, null, false, false));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("stripStateScenarios")
	@DisplayName("[BC] Estado da faixa - cupom exposto somente quando ligado e selecionado")
	void stripStateScenarios(String description, boolean enabled, UUID couponId, boolean expectedEnabled,
			boolean expectedCouponVisible) {
		when(couponStripGateway.findFirst()).thenReturn(Optional.of(CouponStrip.create(enabled, couponId)));
		when(couponGateway.findById(any())).thenReturn(Optional.of(buildCoupon()));

		CouponStrip couponStrip = couponStripService.getStrip();
		boolean couponVisible = couponStripService.findStripCoupon().isPresent();

		assertEquals(expectedEnabled, Boolean.TRUE.equals(couponStrip.getEnabled()), description);
		assertEquals(expectedCouponVisible, couponVisible, description);
	}
}
