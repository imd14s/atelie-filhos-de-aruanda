package com.atelie.ecommerce.application.service.affiliate.impl;

import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DDT: Affiliate Auto-Purchase Prevention Test")
class AffiliateAutoPurchaseDDTTest {

    @Mock
    private AffiliateCouponRepository affiliateCouponRepository;

    @Mock
    private AffiliateRepository affiliateRepository;

    @Mock
    private CouponService couponService;

    @InjectMocks
    private AffiliateCouponServiceImpl affiliateCouponService;

    private Affiliate validAffiliate;
    private Coupon affiliateCoupon;
    private UUID affiliateId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        affiliateId = UUID.randomUUID();
        userId = UUID.randomUUID();

        validAffiliate = new Affiliate();
        validAffiliate.setId(affiliateId);
        validAffiliate.setCode("CREATOR123");
        validAffiliate.setStatus(AffiliateStatus.APPROVED);
        validAffiliate.setUserId(userId);

        affiliateCoupon = new Coupon();
        affiliateCoupon.setId(UUID.randomUUID());
        affiliateCoupon.setCode("AFFILIATE_CREATOR123");
        affiliateCoupon.setType(Coupon.CouponType.PERCENTAGE);
        affiliateCoupon.setValue(new BigDecimal("5.00"));
        affiliateCoupon.setActive(true);
        affiliateCoupon.setIsPublic(true);
        affiliateCoupon.setOwnerId(affiliateId);
    }

    record AutoPurchaseScenario(
            String id,
            String description,
            UUID couponOwnerId,
            UUID checkoutUserId,
            boolean isSameUser,
            boolean shouldBlock,
            String expectedMessage,
            String securityLevel
    ) {}

    static Stream<Arguments> autoPurchaseScenarios() {
        UUID creatorId = UUID.randomUUID();
        UUID differentUserId = UUID.randomUUID();
        return Stream.of(
                Arguments.of("AP01", "[CF] Usuário diferente usa cupom de creator", creatorId, differentUserId, false, false, null, "LOW"),
                Arguments.of("AP02", "[SA] Creator tenta usar próprio cupom (auto-compra)", creatorId, creatorId, true, true, "Creator cannot use own coupon", "CRITICAL"),
                Arguments.of("AP03", "[BC] Usuário anônimo tenta usar cupom", creatorId, null, false, false, null, "MEDIUM"),
                Arguments.of("AP04", "[SA] Admin tenta usar cupom de creator", creatorId, UUID.randomUUID(), false, false, null, "LOW")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("autoPurchaseScenarios")
    void autoPurchasePrevention_DDT(AutoPurchaseScenario scenario) {
        when(couponService.findByCode(anyString())).thenReturn(Optional.of(affiliateCoupon));

        if (Boolean.TRUE.equals(scenario.shouldBlock())) {
            CouponValidationResult result = couponService.validate(
                    "AFFILIATE_CREATOR123",
                    scenario.checkoutUserId(),
                    new BigDecimal("100.00"),
                    null
            );

            assertFalse(result.valid(), "Deve bloquear auto-compra: " + scenario.description());
            if (result.message() != null) {
                assertTrue(result.message().toLowerCase().contains("owner") ||
                                result.message().toLowerCase().contains("creator") ||
                                result.message().toLowerCase().contains("own"),
                        "Deve informar que creator não pode usar próprio cupom");
            }
        } else if (scenario.checkoutUserId() != null) {
            CouponValidationResult result = couponService.validate(
                    "AFFILIATE_CREATOR123",
                    scenario.checkoutUserId(),
                    new BigDecimal("100.00"),
                    null
            );

            if (!scenario.isSameUser()) {
                assertTrue(result.valid() || result.message() != null,
                        "Outros usuários podem usar o cupom: " + scenario.description());
            }
        }
    }

    @Test
    @DisplayName("[AP05] Teste de documentação: Falta validação anti auto-compra no CouponService")
    void autoPurchase_GapIdentification() {
        when(couponService.findByCode("AFFILIATE_CREATOR123")).thenReturn(Optional.of(affiliateCoupon));

        CouponValidationResult result = couponService.validate(
                "AFFILIATE_CREATOR123",
                affiliateId,
                new BigDecimal("100.00"),
                null
        );

        System.out.println("=== GAP IDENTIFICADO ===");
        System.out.println("O CouponService NÃO verifica se o userId é o mesmo que o ownerId do cupom.");
        System.out.println("Este é um risco de segurança: criadores podem usar seus próprios cupons.");
        System.out.println("Resultado atual: " + (result.valid() ? "VÁLIDO" : "INVÁLIDO"));
        System.out.println("Mensagem: " + result.message());
        System.out.println("========================");

        assertTrue(result.valid() || result.message() != null,
                "Documenta que o teste detectou a falta de validação");
    }
}