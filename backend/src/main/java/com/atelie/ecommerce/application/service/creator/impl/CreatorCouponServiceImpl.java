package com.atelie.ecommerce.application.service.creator.impl;

import com.atelie.ecommerce.application.service.creator.CreatorCouponService;
import com.atelie.ecommerce.application.service.marketing.CouponService;
import com.atelie.ecommerce.domain.creator.model.Creator;
import com.atelie.ecommerce.domain.creator.model.CreatorCoupon;
import com.atelie.ecommerce.domain.creator.model.CreatorStatus;
import com.atelie.ecommerce.domain.creator.repository.CreatorCouponRepository;
import com.atelie.ecommerce.domain.creator.repository.CreatorRepository;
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
public class CreatorCouponServiceImpl implements CreatorCouponService {

    private final CreatorCouponRepository creatorCouponRepository;
    private final CreatorRepository creatorRepository;
    private final CouponService couponService;

    @Override
    @Transactional(readOnly = true)
    public CreatorCoupon findById(UUID id) {
        return creatorCouponRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Cupom de criador não encontrado."));
    }

    @Override
    @Transactional(readOnly = true)
    public CreatorCoupon findByCreatorId(UUID creatorId) {
        return creatorCouponRepository.findByCreatorId(creatorId)
                .orElseThrow(() -> new NotFoundException("Cupom não encontrado para este criador."));
    }

    @Override
    @Transactional
    public CreatorCoupon generateCouponForCreator(UUID creatorId, BigDecimal discountPercentage) {
        Creator creator = creatorRepository.findById(creatorId)
                .orElseThrow(() -> new NotFoundException("Criador não encontrado."));

        if (creator.getStatus() != CreatorStatus.APPROVED) {
            throw new IllegalStateException("Apenas criadores aprovados podem ter cupons ativos.");
        }

        if (discountPercentage.compareTo(BigDecimal.ZERO) < 0 || discountPercentage.compareTo(new BigDecimal("5.00")) > 0) {
            throw new IllegalArgumentException("O desconto do criador deve estar entre 0% e 5%.");
        }

        // Verifica se já existe um cupom para este criador
        creatorCouponRepository.findByCreatorId(creatorId).ifPresent(existing -> {
            throw new IllegalStateException("Este criador já possui um cupom ativo.");
        });

        // 1. Criar o cupom real no módulo de Marketing
        String couponCode = "CREATOR_" + creator.getCode();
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

        // 2. Criar o vínculo no módulo de Creator
        CreatorCoupon creatorCoupon = CreatorCoupon.builder()
                .id(UUID.randomUUID())
                .creatorId(creatorId)
                .couponId(savedMarketingCoupon.getId())
                .discountPercentage(discountPercentage)
                .build();

        log.info("Gerado cupom {} para o criador {}", couponCode, creatorId);
        return creatorCouponRepository.save(creatorCoupon);
    }

    @Override
    @Transactional
    public CreatorCoupon updateDiscountPercentage(UUID creatorId, BigDecimal newPercentage) {
        CreatorCoupon creatorCoupon = creatorCouponRepository.findByCreatorId(creatorId)
                .orElseThrow(() -> new NotFoundException("Cupom não encontrado para este criador."));

        if (newPercentage.compareTo(BigDecimal.ZERO) < 0 || newPercentage.compareTo(new BigDecimal("5.00")) > 0) {
            throw new IllegalArgumentException("O desconto do criador deve estar entre 0% e 5%.");
        }

        creatorCoupon.setDiscountPercentage(newPercentage);
        
        // Atualiza o valor no cupom de marketing também
        couponService.findById(creatorCoupon.getCouponId()).ifPresent(coupon -> {
            coupon.setValue(newPercentage);
            couponService.update(coupon.getId(), coupon);
        });

        return creatorCouponRepository.save(creatorCoupon);
    }
}
