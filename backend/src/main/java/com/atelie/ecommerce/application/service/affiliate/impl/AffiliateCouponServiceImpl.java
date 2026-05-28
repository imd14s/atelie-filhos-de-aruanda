package com.atelie.ecommerce.application.service.affiliate.impl;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.application.service.affiliate.AffiliateCouponService;
import com.atelie.ecommerce.domain.affiliate.gateway.AffiliateCouponUsageGateway;
import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.model.AffiliateCoupon;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateCouponRepository;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.marketing.model.vo.CouponValidationResult;

/**
 * Implementation of {@link AffiliateCouponService}.
 * Self-contained — does NOT depend on the generic coupons table or CouponService.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AffiliateCouponServiceImpl implements AffiliateCouponService {

private final AffiliateCouponRepository affiliateCouponRepository;
private final AffiliateRepository affiliateRepository;
private final AffiliateCouponUsageGateway affiliateCouponUsageGateway;

@Override
@Transactional(readOnly = true)
public AffiliateCoupon findById(UUID id) {
return affiliateCouponRepository.findById(id)
.orElseThrow(() -> new NotFoundException("Cupom de criador não encontrado."));
}

@Override
@Transactional(readOnly = true)
public AffiliateCoupon findByAffiliateId(UUID affiliateId) {
return affiliateCouponRepository.findByAffiliateId(affiliateId)
.orElseThrow(() -> new NotFoundException("Cupom não encontrado para este criador."));
}

@Override
@Transactional(readOnly = true)
public Optional<AffiliateCoupon> findByAffiliateIdOptional(UUID affiliateId) {
return affiliateCouponRepository.findByAffiliateId(affiliateId);
}

@Override
@Transactional(readOnly = true)
public Optional<AffiliateCoupon> findByCode(String code) {
return affiliateCouponRepository.findByCode(code);
}

@Override
@Transactional
public AffiliateCoupon createAffiliateCoupon(UUID affiliateId, String code, BigDecimal discountPercentage) {
if (code == null || code.isBlank()) {
throw new IllegalArgumentException("Código do cupom é obrigatório.");
}

if (!AffiliateCoupon.isValidDiscountPercentage(discountPercentage)) {
throw new IllegalArgumentException("O desconto do criador deve estar entre 0% e 5%.");
}

if (affiliateCouponRepository.existsByAffiliateId(affiliateId)) {
throw new IllegalStateException("Este criador já possui um cupom ativo.");
}

if (affiliateCouponRepository.findByCode(code).isPresent()) {
throw new IllegalArgumentException("Código de cupom já existe: " + code);
}

AffiliateCoupon affiliateCoupon = AffiliateCoupon.builder()
.id(UUID.randomUUID())
.affiliateId(affiliateId)
.code(code)
.discountPercentage(discountPercentage)
.active(true)
.usedCount(0)
.usageLimitPerUser(null)
.build();

log.info("Criado cupom {} para o criador {}", code, affiliateId);
return affiliateCouponRepository.save(affiliateCoupon);
}

@Override
@Transactional
public AffiliateCoupon updateDiscountPercentage(UUID affiliateId, BigDecimal newPercentage) {
AffiliateCoupon affiliateCoupon = affiliateCouponRepository.findByAffiliateId(affiliateId)
.orElseThrow(() -> new NotFoundException("Cupom não encontrado para este criador."));

if (!AffiliateCoupon.isValidDiscountPercentage(newPercentage)) {
throw new IllegalArgumentException("O desconto do criador deve estar entre 0% e 5%.");
}

affiliateCoupon.setDiscountPercentage(newPercentage);
return affiliateCouponRepository.save(affiliateCoupon);
}

@Override
@Transactional(readOnly = true)
public CouponValidationResult validate(String code, UUID userId, BigDecimal cartTotal) {
AffiliateCoupon coupon = affiliateCouponRepository.findByCode(code)
.orElseThrow(() -> new NotFoundException("Cupom não encontrado."));

if (!Boolean.TRUE.equals(coupon.getActive())) {
return CouponValidationResult.invalid("Este cupom está inativo.");
}

// Anti self-use: affiliate cannot use their own coupon
try {
Affiliate affiliate = affiliateRepository.findById(coupon.getAffiliateId())
.orElse(null);
if (affiliate != null && affiliate.getUserId().equals(userId)) {
return CouponValidationResult.invalid("Criadores não podem usar seus próprios cupons.");
}
} catch (Exception ignored) {
// Allow the coupon if lookup fails
}

// Per-user usage limit
if (coupon.getUsageLimitPerUser() != null && coupon.getUsageLimitPerUser() > 0 && userId != null) {
int userUsageCount = affiliateCouponUsageGateway.getUsageCount(coupon.getId(), userId);
if (userUsageCount >= coupon.getUsageLimitPerUser()) {
return CouponValidationResult.invalid("Você atingiu o limite de uso deste cupom.");
}
}

BigDecimal discountAmount = cartTotal.multiply(coupon.getDiscountPercentage())
.divide(new BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);

return CouponValidationResult.valid(null, discountAmount);
}

@Override
@Transactional
public void incrementUsage(String code, UUID userId, UUID orderId) {
affiliateCouponRepository.findByCode(code).ifPresent(coupon -> {
coupon.setUsedCount((coupon.getUsedCount() != null ? coupon.getUsedCount() : 0) + 1);
affiliateCouponRepository.save(coupon);

if (userId != null) {
affiliateCouponUsageGateway.incrementUsage(coupon.getId(), userId, orderId);
}
});
}

@Override
@Transactional
public void decrementUsage(String code, UUID userId) {
affiliateCouponRepository.findByCode(code).ifPresent(coupon -> {
if (coupon.getUsedCount() != null && coupon.getUsedCount() > 0) {
coupon.setUsedCount(coupon.getUsedCount() - 1);
affiliateCouponRepository.save(coupon);
}

if (userId != null) {
affiliateCouponUsageGateway.decrementUsage(coupon.getId(), userId);
}
});
}
}
