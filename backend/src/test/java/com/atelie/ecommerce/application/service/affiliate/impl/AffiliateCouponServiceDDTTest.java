package com.atelie.ecommerce.application.service.affiliate.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.atelie.ecommerce.domain.affiliate.gateway.AffiliateCouponUsageGateway;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;

/**
 * DDT Tests for AffiliateCouponService. Focuses on business rules for
 * self-contained affiliate coupon creation and management.
 */
class AffiliateCouponServiceDDTTest {

@Mock
private AffiliateCouponRepository affiliateCouponRepository;

@Mock
private AffiliateRepository affiliateRepository;

@Mock
private AffiliateCouponUsageGateway affiliateCouponUsageGateway;

@InjectMocks
private AffiliateCouponServiceImpl affiliateCouponService;

@BeforeEach
void setUp() {
MockitoAnnotations.openMocks(this);
}

@Nested
@DisplayName("Criação de Cupom para Affiliate")
class CreateAffiliateCoupon {

@ParameterizedTest
@MethodSource("provideValidCreationScenarios")
@DisplayName("[CF] {0}")
void createValidCoupon(CreationScenario scenario) {
// Arrange
when(affiliateCouponRepository.existsByAffiliateId(scenario.affiliateId)).thenReturn(false);
when(affiliateCouponRepository.findByCode(anyString())).thenReturn(Optional.empty());
when(affiliateCouponRepository.save(any(AffiliateCoupon.class))).thenAnswer(i -> i.getArgument(0));

// Act
AffiliateCoupon result = affiliateCouponService.createAffiliateCoupon(scenario.affiliateId,
scenario.code, scenario.discount);

// Assert
assertNotNull(result);
assertEquals(scenario.affiliateId, result.getAffiliateId());
assertEquals(scenario.code, result.getCode());
assertEquals(scenario.discount, result.getDiscountPercentage());
assertTrue(result.getActive());

verify(affiliateCouponRepository).save(any(AffiliateCoupon.class));
}

static Stream<CreationScenario> provideValidCreationScenarios() {
UUID id1 = UUID.randomUUID();
return Stream.of(
new CreationScenario("T01: Criação simples 5%", id1, "JOAO123", new BigDecimal("5.00")),
new CreationScenario("T02: Criação com 2.5%", UUID.randomUUID(), "MARIA456", new BigDecimal("2.50")),
new CreationScenario("T03: Criação com 0% de desconto", UUID.randomUUID(), "ZERO789", BigDecimal.ZERO));
}

@ParameterizedTest
@MethodSource("provideInvalidCreationScenarios")
@DisplayName("[FE/SI] {0}")
void createInvalidCoupon(InvalidScenario scenario) {
// Arrange
if (scenario.alreadyExists) {
when(affiliateCouponRepository.existsByAffiliateId(scenario.affiliateId)).thenReturn(true);
} else {
when(affiliateCouponRepository.existsByAffiliateId(scenario.affiliateId)).thenReturn(false);
}
if (scenario.codeConflict) {
when(affiliateCouponRepository.findByCode(scenario.code))
.thenReturn(Optional.of(AffiliateCoupon.builder().build()));
} else {
when(affiliateCouponRepository.findByCode(scenario.code)).thenReturn(Optional.empty());
}

// Act & Assert
assertThrows(scenario.expectedException, () -> {
affiliateCouponService.createAffiliateCoupon(scenario.affiliateId, scenario.code, scenario.discount);
});
}

static Stream<InvalidScenario> provideInvalidCreationScenarios() {
return Stream.of(
new InvalidScenario("T04: Falha - Desconto > 5%", UUID.randomUUID(), "CODE1", false, false,
new BigDecimal("5.01"), IllegalArgumentException.class),
new InvalidScenario("T05: Falha - Desconto negativo", UUID.randomUUID(), "CODE2", false, false,
new BigDecimal("-1.00"), IllegalArgumentException.class),
new InvalidScenario("T06: Falha - Affiliate já tem cupom", UUID.randomUUID(), "CODE3", true, false,
new BigDecimal("5.00"), IllegalStateException.class),
new InvalidScenario("T07: Falha - Código já existe", UUID.randomUUID(), "CODE4", false, true,
new BigDecimal("5.00"), IllegalArgumentException.class),
new InvalidScenario("T08: Falha - Código em branco", UUID.randomUUID(), "", false, false,
new BigDecimal("5.00"), IllegalArgumentException.class));
}
}

/**
 * Affiliate coupons intentionally do not expose total/per-account usage limits
 * (regra de negócio confirmada pelo product owner). These tests freeze that
 * contract so a future change to AffiliateCouponServiceImpl that introduces
 * a limit by accident is caught by CI.
 */
@Nested
@DisplayName("Affiliate coupons — sem limite de quantidade e sem limite por conta")
class AffiliateCouponLimits {

	@org.junit.jupiter.api.Test
	@DisplayName("createAffiliateCoupon: cupom criado sai com usageLimitPerUser null (sem limite por conta)")
	void create_LeavesUsageLimitPerUserNull() {
		UUID affiliateId = UUID.randomUUID();
		when(affiliateCouponRepository.existsByAffiliateId(affiliateId)).thenReturn(false);
		when(affiliateCouponRepository.findByCode(anyString())).thenReturn(Optional.empty());
		when(affiliateCouponRepository.save(any(AffiliateCoupon.class))).thenAnswer(i -> i.getArgument(0));

		AffiliateCoupon result = affiliateCouponService.createAffiliateCoupon(affiliateId, "AFFCODE1",
				new BigDecimal("5.00"));

		assertNull(result.getUsageLimitPerUser(),
				"cupom de afiliado nasce sem limite por conta — não pode adicionar default");
	}

	@org.junit.jupiter.api.Test
	@DisplayName("AffiliateCoupon domain model: NÃO expõe usageLimit no builder (sem limite total)")
	void domainModel_DoesNotExposeUsageLimit() {
		boolean hasUsageLimitMethod = false;
		for (java.lang.reflect.Method method : AffiliateCoupon.AffiliateCouponBuilder.class.getMethods()) {
			if ("usageLimit".equals(method.getName())) {
				hasUsageLimitMethod = true;
				break;
			}
		}
		assertFalse(hasUsageLimitMethod,
				"AffiliateCoupon não deve ter builder usageLimit — afiliado é ilimitado por design");
	}

	@org.junit.jupiter.api.Test
	@DisplayName("validate: usuário pode usar N vezes o mesmo cupom de afiliado (sem limite por conta)")
	void validate_AllowsUnlimitedUsesPerUser() {
		UUID affiliateId = UUID.randomUUID();
		UUID couponId = UUID.randomUUID();
		UUID userId = UUID.randomUUID();
		UUID affiliateUserId = UUID.randomUUID();
		AffiliateCoupon coupon = AffiliateCoupon.builder().id(couponId).affiliateId(affiliateId).code("AFF5")
				.discountPercentage(new BigDecimal("5.00")).active(true).usedCount(99).usageLimitPerUser(null)
				.build();
		com.atelie.ecommerce.domain.affiliate.model.Affiliate affiliate =
				com.atelie.ecommerce.domain.affiliate.model.Affiliate.builder().id(affiliateId)
						.userId(affiliateUserId).build();

		when(affiliateCouponRepository.findByCode("AFF5")).thenReturn(Optional.of(coupon));
		when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));

		for (int i = 0; i < 5; i++) {
			com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult result =
					affiliateCouponService.validate("AFF5", userId, BigDecimal.valueOf(100));
			assertTrue(result.valid(),
					"chamada " + (i + 1) + " deve ser válida — afiliado não tem limite por conta");
			// A "conta" tem de bater todas as vezes: 5% de 100 = 5,00 (não basta validar o boolean).
			assertEquals(0, new BigDecimal("5.00").compareTo(result.discountAmount()),
					"desconto de afiliado deve ser 5% do cartTotal (5,00) em toda chamada");
		}
		// affiliateCouponUsageGateway.getUsageCount nunca deveria ser consultado, pois o if é pulado quando limit=null
		verify(affiliateCouponUsageGateway, never()).getUsageCount(any(), any());
	}

	@org.junit.jupiter.api.Test
	@DisplayName("validate: desconto = discountPercentage% do cartTotal (HALF_UP, escala 2)")
	void validate_ComputesPercentageDiscountWithRounding() {
		UUID affiliateId = UUID.randomUUID();
		AffiliateCoupon coupon = AffiliateCoupon.builder().id(UUID.randomUUID()).affiliateId(affiliateId).code("AFF5")
				.discountPercentage(new BigDecimal("5.00")).active(true).usedCount(0).usageLimitPerUser(null).build();
		com.atelie.ecommerce.domain.affiliate.model.Affiliate affiliate =
				com.atelie.ecommerce.domain.affiliate.model.Affiliate.builder().id(affiliateId)
						.userId(UUID.randomUUID()).build();
		when(affiliateCouponRepository.findByCode("AFF5")).thenReturn(Optional.of(coupon));
		when(affiliateRepository.findById(affiliateId)).thenReturn(Optional.of(affiliate));

		// 5% de 200,00 = 10,00 (exato)
		assertEquals(0, new BigDecimal("10.00").compareTo(
				affiliateCouponService.validate("AFF5", UUID.randomUUID(), new BigDecimal("200.00")).discountAmount()),
				"5% de 200,00 = 10,00");
		// 5% de 99,90 = 4,995 → 5,00 (HALF_UP, escala 2)
		assertEquals(0, new BigDecimal("5.00").compareTo(
				affiliateCouponService.validate("AFF5", UUID.randomUUID(), new BigDecimal("99.90")).discountAmount()),
				"5% de 99,90 = 4,995 arredonda para 5,00 (HALF_UP)");
		// 5% de 33,33 = 1,6665 → 1,67 (HALF_UP)
		assertEquals(0, new BigDecimal("1.67").compareTo(
				affiliateCouponService.validate("AFF5", UUID.randomUUID(), new BigDecimal("33.33")).discountAmount()),
				"5% de 33,33 = 1,6665 arredonda para 1,67 (HALF_UP)");
	}
}

record CreationScenario(String description, UUID affiliateId, String code, BigDecimal discount) {
}

record InvalidScenario(String description, UUID affiliateId, String code, boolean alreadyExists,
boolean codeConflict, BigDecimal discount, Class<? extends Throwable> expectedException) {
}
}
