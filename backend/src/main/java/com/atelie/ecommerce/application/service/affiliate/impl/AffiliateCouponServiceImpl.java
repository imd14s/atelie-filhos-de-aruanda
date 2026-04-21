package com.atelie.ecommerce.application.service.affiliate.impl;

import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateStatus;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.model.Coupon;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AffiliateCouponServiceImpl implements AffiliateCouponService {

    private final AffiliateCouponRepository affiliateCouponRepository;
    private final AffiliateRepository affiliateRepository;
    private final CouponService couponService;

    @Override
    @Transactional(readOnly = true)
    public AffiliateCoupon findById(UUID couponId) {
        return affiliateCouponRepository.findById(couponId)
                .orElseThrow(() -> new NotFoundException("Cupom de criador não encontrado."));
    }

    @Override
    @Transactional(readOnly = true)
    public AffiliateCoupon findByAffiliateId(UUID affiliateId) {
        return affiliateCouponRepository.findByAffiliateId(affiliateId)
                .orElseThrow(() -> new NotFoundException("Cupom não encontrado para este criador."));
    }

    @Override
    @Transactional
    public AffiliateCoupon generateCouponForAffiliate(UUID affiliateId, BigDecimal discountPercentage) {
        Affiliate affiliate = affiliateRepository.findById(affiliateId)
                .orElseThrow(() -> new NotFoundException("Criador não encontrado."));

        if (affiliate.getStatus() != AffiliateStatus.APPROVED) {
            throw new IllegalStateException("Apenas criadores aprovados podem ter cupons ativos.");
        }

        if (discountPercentage.compareTo(BigDecimal.ZERO) < 0 || discountPercentage.compareTo(new BigDecimal("5.00")) > 0) {
            throw new IllegalArgumentException("O desconto do criador deve estar entre 0% e 5%.");
        }

        // Verifica se já existe um cupom para este criador
        affiliateCouponRepository.findByAffiliateId(affiliateId).ifPresent(existing -> {
            throw new IllegalStateException("Este criador já possui um cupom ativo.");
        });

        // 1. Criar o cupom real no módulo de Marketing
        String couponCode = "AFFILIATE_" + affiliate.getCode();
        Coupon marketingCoupon = Coupon.builder()
                .code(couponCode)
                .type(Coupon.CouponType.PERCENTAGE)
                .value(discountPercentage)
                .active(true)
                .isPublic(true) // Criadores precisam que seu cupom seja público para compartilhamento
                .usageLimit(null) // Sem limite total por padrão
                .usageLimitPerUser(1) // Geralmente 1 uso por cliente para cupons de criador
                .build();

        Coupon savedMarketingCoupon = couponService.create(marketingCoupon);

        // 2. Criar o vínculo no módulo de Affiliate
        AffiliateCoupon affiliateCoupon = AffiliateCoupon.builder()
                .id(UUID.randomUUID())
                .affiliateId(affiliateId)
                .couponId(savedMarketingCoupon.getId())
                .discountPercentage(discountPercentage)
                .build();

        log.info("Gerado cupom {} para o criador {}", couponCode, affiliateId);
        return affiliateCouponRepository.save(affiliateCoupon);
    }

    @Override
    @Transactional
    public AffiliateCoupon updateDiscountPercentage(UUID affiliateId, BigDecimal newPercentage) {
        AffiliateCoupon affiliateCoupon = affiliateCouponRepository.findByAffiliateId(affiliateId)
                .orElseThrow(() -> new NotFoundException("Cupom não encontrado para este criador."));

        if (newPercentage.compareTo(BigDecimal.ZERO) < 0 || newPercentage.compareTo(new BigDecimal("5.00")) > 0) {
            throw new IllegalArgumentException("O desconto do criador deve estar entre 0% e 5%.");
        }

        affiliateCoupon.setDiscountPercentage(newPercentage);
        
        // Atualiza o valor no cupom de marketing também
        couponService.findById(affiliateCoupon.getCouponId()).ifPresent(coupon -> {
            coupon.setValue(newPercentage);
            couponService.update(coupon.getId(), coupon);
        });

        return affiliateCouponRepository.save(affiliateCoupon);
    }
}
