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

record CreationScenario(String description, UUID affiliateId, String code, BigDecimal discount) {
}

record InvalidScenario(String description, UUID affiliateId, String code, boolean alreadyExists,
boolean codeConflict, BigDecimal discount, Class<? extends Throwable> expectedException) {
}
}
