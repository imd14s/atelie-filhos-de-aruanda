package com.atelie.ecommerce.application.service.marketing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.domain.catalog.model.ProductVariant;
import com.atelie.ecommerce.domain.catalog.repository.ProductVariantRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.gateway.CouponGateway;
import com.atelie.ecommerce.domain.marketing.gateway.CouponUserUsageGateway;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import com.atelie.ecommerce.domain.subscription.service.SubscriptionValidationService;

@ExtendWith(MockitoExtension.class)
class CouponServiceTest {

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

	private static final UUID USER_ID = UUID.randomUUID();
	private static final UUID COUPON_ID = UUID.randomUUID();
	private static final String CODE = "OFF10";

  @Test
  @DisplayName("create - Sucesso")
  void create_Success() {
    Coupon coupon = new Coupon();
    coupon.setCode(CODE);
    coupon.setType(Coupon.CouponType.PERCENTAGE);
    coupon.setValue(new BigDecimal("10"));
    when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
    when(couponGateway.save(coupon)).thenReturn(coupon);

    Coupon result = couponService.create(coupon);

    assertNotNull(result);
    verify(couponGateway).save(coupon);
  }

	@Test
	@DisplayName("create - Código Duplicado")
	void create_DuplicateCode_ThrowsException() {
		Coupon coupon = new Coupon();
		coupon.setCode(CODE);
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

		assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
	}

	record ValidateTestCase(String description, LocalDateTime endDate, Integer usageLimit, Integer usedCount,
			BigDecimal minPurchase, UUID ownerId, List<UUID> validProductIds, BigDecimal cartTotal,
			List<String> cartProductIds, UUID currentUserId, Boolean isPublic, Boolean requiresSubscription,
			Integer usageLimitPerUser, Integer userUsageCount, boolean hasActiveSubscription, boolean expectedValid,
			String expectedMessage, String expectedErrorType, String securityLevel) {
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("validateScenarios")
	void validate_Ddt(ValidateTestCase testCase) {
		Coupon coupon = new Coupon();
		coupon.setCode(CODE);
		coupon.setEndDate(testCase.endDate);
		coupon.setUsageLimit(testCase.usageLimit);
		coupon.setUsedCount(testCase.usedCount != null ? testCase.usedCount : 0);
		coupon.setMinPurchaseValue(testCase.minPurchase);
		coupon.setOwnerId(testCase.ownerId);
		coupon.setValidProductIds(testCase.validProductIds);
		coupon.setIsPublic(testCase.isPublic);
		coupon.setRequiresSubscription(testCase.requiresSubscription);
		coupon.setUsageLimitPerUser(testCase.usageLimitPerUser);

		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

		if (testCase.cartProductIds != null) {
			for (String idStr : testCase.cartProductIds) {
				try {
					UUID variantId = UUID.fromString(idStr);
					ProductVariant variant = ProductVariant.builder().id(variantId).productId(variantId).build();
					lenient().when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));
				} catch (Exception ignored) {
				}
			}
		}

		if (testCase.usageLimitPerUser != null && testCase.usageLimitPerUser > 0) {
			when(couponUserUsageGateway.getUsageCount(any(), eq(testCase.currentUserId)))
					.thenReturn(testCase.userUsageCount != null ? testCase.userUsageCount : 0);
		}

		if (Boolean.TRUE.equals(testCase.requiresSubscription)) {
			when(subscriptionValidationService.hasActiveSubscription(testCase.currentUserId))
					.thenReturn(testCase.hasActiveSubscription);
		}

		CouponValidationResult result = couponService.validate(CODE, testCase.currentUserId, testCase.cartTotal,
				testCase.cartProductIds);

		assertEquals(testCase.expectedValid, result.valid(), testCase.description);
		if (!testCase.expectedValid) {
			assertEquals(testCase.expectedMessage, result.message());
		}
	}

	static Stream<Arguments> validateScenarios() {
		UUID otherUser = UUID.randomUUID();
		UUID prodA = UUID.randomUUID();
		UUID prodB = UUID.randomUUID();

		return Stream.of(Arguments.of(new ValidateTestCase("Válido - Sem restrições", null, null, null, null, null,
				null, BigDecimal.valueOf(100), null, USER_ID, null, null, null, null, false, true, null, null, "LOW")),
				Arguments.of(new ValidateTestCase("Erro - Expirado", LocalDateTime.now().minusDays(1), null, null, null,
						null, null, BigDecimal.valueOf(100), null, USER_ID, null, null, null, null, false, false,
						"Este cupom expirou.", "EXPIRED", "MEDIUM")),
				Arguments.of(new ValidateTestCase("Erro - Limite de uso", null, 5, 5, null, null, null,
						BigDecimal.valueOf(100), null, USER_ID, null, null, null, null, false, false,
						"Este cupom atingiu o limite de uso.", "USAGE_LIMIT_REACHED", "MEDIUM")),
				Arguments.of(new ValidateTestCase("Erro - Valor mínimo", null, null, null, BigDecimal.valueOf(200),
						null, null, BigDecimal.valueOf(100), null, USER_ID, null, null, null, null, false, false,
						"Valor mínimo para este cupom: R$ 200", "MIN_PURCHASE_NOT_MET", "LOW")),
				Arguments.of(new ValidateTestCase("Erro - Dono diferente (isPublic=false)", null, null, null, null,
						otherUser, null, BigDecimal.valueOf(100), null, USER_ID, false, null, null, null, false, false,
						"Este cupom é exclusivo.", "OWNER_MISMATCH", "MEDIUM")),
				Arguments.of(new ValidateTestCase("Erro - Produtos específicos (carrinho vazio)", null, null, null,
						null, null, List.of(prodA), BigDecimal.valueOf(100), null, USER_ID, null, null, null, null,
						false, false, "Este cupom é válido apenas para produtos específicos.", "PRODUCT_RESTRICTION",
						"LOW")),
				Arguments.of(new ValidateTestCase("Erro - Produto não permitido (inclui ID inválido)", null, null, null,
						null, null, List.of(prodA), BigDecimal.valueOf(100), List.of(prodB.toString(), "invalid-uuid"),
						USER_ID, null, null, null, null, false, false,
						"Este cupom não é válido para os produtos no seu carrinho.", "PRODUCT_NOT_ALLOWED", "MEDIUM")),
				Arguments.of(new ValidateTestCase("Sucesso - Produto permitido", null, null, null, null, null,
						List.of(prodA), BigDecimal.valueOf(100), List.of(prodA.toString()), USER_ID, null, null, null,
						null, false, true, null, null, "LOW")),
				Arguments.of(new ValidateTestCase("Erro - Cupom exclusivo (não é owner)", null, null, null, null,
						otherUser, null, BigDecimal.valueOf(100), null, USER_ID, false, null, null, null, false, false,
						"Este cupom é exclusivo.", "EXCLUSIVE_COUPON", "MEDIUM")),
				Arguments.of(new ValidateTestCase("Sucesso - Cupom público (isPublic=true)", null, null, null, null,
						otherUser, null, BigDecimal.valueOf(100), null, USER_ID, true, null, null, null, false, true,
						null, null, "LOW")),
				Arguments.of(new ValidateTestCase("Erro - Requer assinatura (sem assinatura)", null, null, null, null,
						null, null, BigDecimal.valueOf(100), null, USER_ID, null, true, null, null, false, false,
						"Este cupom requer assinatura ativa.", "SUBSCRIPTION_REQUIRED", "MEDIUM")),
				Arguments.of(new ValidateTestCase("Sucesso - Requer assinatura (com assinatura)", null, null, null,
						null, null, null, BigDecimal.valueOf(100), null, USER_ID, null, true, null, null, true, true,
						null, null, "LOW")),
				Arguments.of(new ValidateTestCase("Erro - Limite por usuário atingido", null, null, null, null, null,
						null, BigDecimal.valueOf(100), null, USER_ID, null, null, 2, 2, false, false,
						"Você atingiu o limite de uso deste cupom.", "USER_USAGE_LIMIT_REACHED", "MEDIUM")),
				Arguments.of(new ValidateTestCase("Sucesso - Limite por usuário não atingido", null, null, null, null,
						null, null, BigDecimal.valueOf(100), null, USER_ID, null, null, 3, 1, false, true, null, null,
						"LOW")),
				Arguments.of(new ValidateTestCase("Sucesso - isPublic=true + requiresSubscription=true + assinatura",
						null, null, null, null, otherUser, null, BigDecimal.valueOf(100), null, USER_ID, true, true,
						null, null, true, true, null, null, "LOW")),
				Arguments.of(new ValidateTestCase("Erro - isPublic=true + requiresSubscription=true + sem assinatura",
						null, null, null, null, otherUser, null, BigDecimal.valueOf(100), null, USER_ID, true, true,
						null, null, false, false, "Este cupom requer assinatura ativa.", "SUBSCRIPTION_REQUIRED",
						"MEDIUM")));
	}

  @Test
  @DisplayName("validate - Cupom Inexistente")
  void validate_CouponNotFound_ThrowsException() {
    when(couponGateway.findByCode(CODE)).thenReturn(Optional.empty());
    when(affiliateCouponService.validate(eq(CODE), eq(USER_ID), eq(BigDecimal.ONE)))
        .thenThrow(new NotFoundException("Cupom não encontrado."));
    assertThrows(NotFoundException.class, () -> couponService.validate(CODE, USER_ID, BigDecimal.ONE, null));
  }

  @Test
  @DisplayName("update - Sucesso")
  void update_Success() {
    Coupon existing = new Coupon();
    Coupon details = new Coupon();
    details.setCode("NEWCODE");
    details.setType(Coupon.CouponType.PERCENTAGE);
    details.setValue(new BigDecimal("10"));

    when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.of(existing));
    when(couponGateway.save(any())).thenAnswer(i -> i.getArgument(0));

    Coupon result = couponService.update(COUPON_ID, details);

    assertEquals("NEWCODE", result.getCode());
    verify(couponGateway).save(any());
  }

  @Test
  @DisplayName("update - Não Encontrado")
  void update_NotFound_ThrowsException() {
    Coupon details = new Coupon();
    details.setType(Coupon.CouponType.PERCENTAGE);
    details.setValue(new BigDecimal("10"));
    when(couponGateway.findById(COUPON_ID)).thenReturn(Optional.empty());
    assertThrows(NotFoundException.class, () -> couponService.update(COUPON_ID, details));
  }

	@Test
	@DisplayName("delete - Sucesso")
	void delete_Success() {
		when(couponGateway.existsById(COUPON_ID)).thenReturn(true);
		couponService.delete(COUPON_ID);
		verify(couponGateway).deleteById(COUPON_ID);
	}

	@Test
	@DisplayName("validate - Variante resolve para Produto Válido")
	void validate_VariantResolvesToValidProduct() {
		UUID variantId = UUID.randomUUID();
		UUID productId = UUID.randomUUID();

		Coupon coupon = new Coupon();
		coupon.setValidProductIds(List.of(productId));
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

		ProductVariant variant = ProductVariant.builder().id(variantId).productId(productId).build();
		when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

		CouponValidationResult result = couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100),
				List.of(variantId.toString()));
		assertTrue(result.valid());
	}

	@Test
	@DisplayName("validate - Variante sem Produto")
	void validate_VariantWithNoProduct() {
		UUID variantId = UUID.randomUUID();
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(new Coupon() {
			{
				setValidProductIds(List.of(UUID.randomUUID()));
			}
		}));

		ProductVariant variant = ProductVariant.builder().id(variantId).productId(null).build();
		when(variantRepository.findById(variantId)).thenReturn(Optional.of(variant));

		CouponValidationResult result = couponService.validate(CODE, USER_ID, BigDecimal.valueOf(100),
				List.of(variantId.toString()));
		assertFalse(result.valid());
	}

	@Test
	@DisplayName("getMyCoupons")
	void getMyCoupons_Success() {
		Pageable pageable = Pageable.ofSize(10);
		when(couponGateway.findMyCoupons(eq(USER_ID), any(Pageable.class))).thenReturn(Page.empty(pageable));
		Page<Coupon> result = couponService.getMyCoupons(USER_ID, pageable);
		assertNotNull(result);
	}

	@Test
	@DisplayName("getPublicCoupons - retorna só públicos, ativos, gerais e não expirados (fita de cupom)")
	void getPublicCoupons_FiltersToAdvertisableCoupons() {
		Coupon publico = new Coupon();
		publico.setCode("PUBLICO10");
		publico.setIsPublic(true);
		publico.setActive(true);

		Coupon naoPublico = new Coupon();
		naoPublico.setCode("PRIVADO");
		naoPublico.setIsPublic(false);
		naoPublico.setActive(true);

		Coupon inativo = new Coupon();
		inativo.setCode("INATIVO");
		inativo.setIsPublic(true);
		inativo.setActive(false);

		Coupon comDono = new Coupon();
		comDono.setCode("AFILIADO");
		comDono.setIsPublic(true);
		comDono.setActive(true);
		comDono.setOwnerId(UUID.randomUUID());

		Coupon expirado = new Coupon();
		expirado.setCode("EXPIRADO");
		expirado.setIsPublic(true);
		expirado.setActive(true);
		expirado.setEndDate(LocalDateTime.now().minusDays(1));

		Coupon esgotado = new Coupon();
		esgotado.setCode("ESGOTADO");
		esgotado.setIsPublic(true);
		esgotado.setActive(true);
		esgotado.setUsageLimit(5);
		esgotado.setUsedCount(5);

		when(couponGateway.findAll())
				.thenReturn(List.of(publico, naoPublico, inativo, comDono, expirado, esgotado));

		Page<Coupon> result = couponService.getPublicCoupons(Pageable.ofSize(10));

		assertEquals(1, result.getTotalElements());
		assertEquals("PUBLICO10", result.getContent().get(0).getCode());
	}

	@Test
	@DisplayName("increment/decrementUsage - Casos Nulos")
	void usageOperations_Nulls() {
		Coupon coupon = new Coupon();
		coupon.setUsedCount(null);
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

		couponService.incrementUsage(CODE, USER_ID);
		assertEquals(1, coupon.getUsedCount());

		coupon.setUsedCount(null);
		couponService.decrementUsage(CODE, USER_ID);
		assertNull(coupon.getUsedCount());
	}

	@Test
	@DisplayName("decrementUsage - Sucesso")
	void decrementUsage_Success() {
		Coupon coupon = new Coupon();
		coupon.setUsedCount(5);
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

		couponService.decrementUsage(CODE, USER_ID);

		assertEquals(4, coupon.getUsedCount());
		verify(couponGateway).save(coupon);
	}

	@Test
	@DisplayName("decrementUsage - Limite Zero")
	void decrementUsage_Zero_NoChange() {
		Coupon coupon = new Coupon();
		coupon.setUsedCount(0);
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));

		couponService.decrementUsage(CODE, USER_ID);
		assertEquals(0, coupon.getUsedCount());
		verify(couponGateway, never()).save(any());
	}

  @Test
  @DisplayName("create - Casos não nulos")
  void create_WithValues() {
    Coupon coupon = new Coupon();
    coupon.setType(Coupon.CouponType.FIXED);
    coupon.setValue(new BigDecimal("10"));
    coupon.setUsedCount(10);
    coupon.setActive(false);
    when(couponGateway.save(coupon)).thenReturn(coupon);

    Coupon result = couponService.create(coupon);

    assertEquals(10, result.getUsedCount());
    assertFalse(result.getActive());
  }

	@Test
	@DisplayName("incrementUsage - Com usuário e uso por usuário")
	void incrementUsage_WithUser() {
		Coupon coupon = new Coupon();
		coupon.setUsedCount(5);
		coupon.setUsageLimitPerUser(3);
		when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
		when(couponGateway.save(any())).thenAnswer(i -> i.getArgument(0));

		couponService.incrementUsage(CODE, USER_ID);

		assertEquals(6, coupon.getUsedCount());
		verify(couponUserUsageGateway).incrementUsage(coupon.getId(), USER_ID);
		verify(couponGateway).save(coupon);
	}

        @Test
        @DisplayName("create - Porcentagem acima de 25% lança exceção")
        void create_PercentageOver25_ThrowsException() {
                Coupon coupon = new Coupon();
                coupon.setCode("PCT30");
                coupon.setType(Coupon.CouponType.PERCENTAGE);
                coupon.setValue(new BigDecimal("26"));

                when(couponGateway.findByCode("PCT30")).thenReturn(Optional.empty());

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
                assertEquals("Desconto máximo permitido é 25%", ex.getMessage());
        }

        @Test
        @DisplayName("create - Porcentagem exatamente 25% sucesso")
        void create_PercentageExactly25_Success() {
                Coupon coupon = new Coupon();
                coupon.setCode("PCT25");
                coupon.setType(Coupon.CouponType.PERCENTAGE);
                coupon.setValue(new BigDecimal("25"));

                when(couponGateway.findByCode("PCT25")).thenReturn(Optional.empty());
                when(couponGateway.save(coupon)).thenReturn(coupon);

                Coupon result = couponService.create(coupon);
                assertNotNull(result);
        }

        @Test
        @DisplayName("create - Valor fixo acima de R$15 lança exceção")
        void create_FixedValueOver15_ThrowsException() {
                Coupon coupon = new Coupon();
                coupon.setCode("FIX20");
                coupon.setType(Coupon.CouponType.FIXED);
                coupon.setValue(new BigDecimal("15.01"));

                when(couponGateway.findByCode("FIX20")).thenReturn(Optional.empty());

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
                assertEquals("Valor fixo máximo permitido é R$ 15,00", ex.getMessage());
        }

        @Test
        @DisplayName("create - Valor fixo exatamente R$15 sucesso")
        void create_FixedValueExactly15_Success() {
                Coupon coupon = new Coupon();
                coupon.setCode("FIX15");
                coupon.setType(Coupon.CouponType.FIXED);
                coupon.setValue(new BigDecimal("15"));

                when(couponGateway.findByCode("FIX15")).thenReturn(Optional.empty());
                when(couponGateway.save(coupon)).thenReturn(coupon);

                Coupon result = couponService.create(coupon);
                assertNotNull(result);
        }

        @Test
        @DisplayName("create - Valor zero lança exceção")
        void create_ZeroValue_ThrowsException() {
                Coupon coupon = new Coupon();
                coupon.setCode("ZERO");
                coupon.setType(Coupon.CouponType.PERCENTAGE);
                coupon.setValue(BigDecimal.ZERO);

                when(couponGateway.findByCode("ZERO")).thenReturn(Optional.empty());

                assertThrows(IllegalArgumentException.class, () -> couponService.create(coupon));
        }

  @Test
  @DisplayName("update - Porcentagem acima de 25% lança exceção")
  void update_PercentageOver25_ThrowsException() {
    Coupon existing = new Coupon();
    existing.setType(Coupon.CouponType.PERCENTAGE);
    existing.setValue(new BigDecimal("10"));

    Coupon details = new Coupon();
    details.setType(Coupon.CouponType.PERCENTAGE);
    details.setValue(new BigDecimal("26"));

    assertThrows(IllegalArgumentException.class, () -> couponService.update(COUPON_ID, details));
    verify(couponGateway, never()).save(any());
  }

  @Test
  @DisplayName("update - Valor fixo acima de R$15 lança exceção")
  void update_FixedValueOver15_ThrowsException() {
    Coupon details = new Coupon();
    details.setType(Coupon.CouponType.FIXED);
    details.setValue(new BigDecimal("16"));

    assertThrows(IllegalArgumentException.class, () -> couponService.update(COUPON_ID, details));
    verify(couponGateway, never()).save(any());
  }

        @Test
        @DisplayName("decrementUsage - Com usuário e uso por usuário")
        void decrementUsage_WithUser() {
                Coupon coupon = new Coupon();
                coupon.setUsedCount(5);
                coupon.setUsageLimitPerUser(3);
                when(couponGateway.findByCode(CODE)).thenReturn(Optional.of(coupon));
                when(couponGateway.save(any())).thenAnswer(i -> i.getArgument(0));

                couponService.decrementUsage(CODE, USER_ID);

                assertEquals(4, coupon.getUsedCount());
                verify(couponUserUsageGateway).decrementUsage(coupon.getId(), USER_ID);
                verify(couponGateway).save(coupon);
        }
}
