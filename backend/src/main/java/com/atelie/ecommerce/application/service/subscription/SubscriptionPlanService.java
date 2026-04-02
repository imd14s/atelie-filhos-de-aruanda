package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.application.mapper.SubscriptionPlanMapper;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionFrequencyRuleEntity;
import com.atelie.ecommerce.infrastructure.persistence.product.entity.ProductEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SubscriptionPlanService {

    private final JpaSubscriptionPlanRepository planRepository;
    private final com.atelie.ecommerce.infrastructure.service.media.MediaStorageService mediaStorageService;

    public SubscriptionPlanService(JpaSubscriptionPlanRepository planRepository,
            com.atelie.ecommerce.infrastructure.service.media.MediaStorageService mediaStorageService) {
        this.planRepository = planRepository;
        this.mediaStorageService = mediaStorageService;
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<SubscriptionPlan> listAll() {
        List<SubscriptionPlanEntity> plans = planRepository.findAll();
        plans.forEach(this::initializePlan);
        return plans.stream().map(SubscriptionPlanMapper::toDomain).collect(java.util.stream.Collectors.toList());
    }

    @Cacheable("subscription-plans")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<SubscriptionPlan> listActive() {
        List<SubscriptionPlanEntity> plans = planRepository.findByActiveTrue();
        plans.forEach(this::initializePlan);
        return plans.stream().map(SubscriptionPlanMapper::toDomain).collect(java.util.stream.Collectors.toList());
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public SubscriptionPlan getById(UUID id) {
        SubscriptionPlanEntity plan = planRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Plano não encontrado"));
        initializePlan(plan);
        return SubscriptionPlanMapper.toDomain(plan);
    }

    private void initializePlan(SubscriptionPlanEntity plan) {
        if (plan.getFrequencyRules() != null) plan.getFrequencyRules().size();
        if (plan.getProducts() != null) {
            plan.getProducts().size();
            plan.getProducts().forEach(p -> {
                if (p.getProduct() != null) {
                    p.getProduct().getName();
                }
            });
        }
    }

    @CacheEvict(value = "subscription-plans", allEntries = true)
    @Transactional
    public SubscriptionPlan save(SubscriptionPlan domain,
            org.springframework.web.multipart.MultipartFile image) {
        
        SubscriptionPlanEntity plan;
        if (domain.getId() != null) {
            plan = planRepository.findById(domain.getId()).orElse(new SubscriptionPlanEntity());
        } else {
            plan = new SubscriptionPlanEntity();
            plan.setId(UUID.randomUUID());
        }

        mapToEntity(domain, plan);

        if (image != null && !image.isEmpty()) {
            try {
                var mediaAsset = mediaStorageService.upload(image, "subscription-plan", true);
                plan.setImageUrl("/api/media/public/" + mediaAsset.getId());
            } catch (Exception e) {
                throw new RuntimeException("Falha ao salvar imagem do plano: " + e.getMessage());
            }
        }

        if (plan.getFrequencyRules() != null) {
            plan.getFrequencyRules().removeIf(rule -> rule == null);
            plan.getFrequencyRules().forEach(rule -> rule.setPlan(plan));
        }

        if (plan.getProducts() != null) {
            plan.getProducts().removeIf(p -> p == null || p.getProduct() == null || p.getProduct().getId() == null);
            plan.getProducts().forEach(p -> {
                p.setPlan(plan);
                p.setId(new SubscriptionPlanProductEntity.SubscriptionPlanProductId(
                        plan.getId(),
                        p.getProduct().getId()));
            });
        }

        return SubscriptionPlanMapper.toDomain(planRepository.save(plan));
    }

    private void mapToEntity(SubscriptionPlan domain, SubscriptionPlanEntity entity) {
        entity.setName(domain.getName());
        entity.setType(domain.getType());
        entity.setDescription(domain.getDescription());
        entity.setDetailedDescription(domain.getDetailedDescription());
        entity.setBasePrice(domain.getBasePrice());
        entity.setMinProducts(domain.getMinProducts());
        entity.setMaxProducts(domain.getMaxProducts());
        entity.setIsCouponPack(domain.getIsCouponPack());
        entity.setCouponBundleCount(domain.getCouponBundleCount());
        entity.setCouponDiscountPercentage(domain.getCouponDiscountPercentage());
        entity.setCouponValidityDays(domain.getCouponValidityDays());
        entity.setActive(domain.getActive());

        if (domain.getFrequencyRules() != null) {
            entity.setFrequencyRules(domain.getFrequencyRules().stream()
                .map(r -> SubscriptionFrequencyRuleEntity.builder()
                    .frequency(r.getFrequency())
                    .discountPercentage(r.getDiscountPercentage())
                    .plan(entity)
                    .build())
                .collect(java.util.stream.Collectors.toList()));
        }

        if (domain.getProducts() != null) {
            entity.setProducts(domain.getProducts().stream()
                .map(p -> {
                    ProductEntity product = new ProductEntity();
                    product.setId(UUID.fromString(p.getProductId()));
                    return SubscriptionPlanProductEntity.builder()
                        .product(product)
                        .quantity(p.getQuantity())
                        .plan(entity)
                        .build();
                })
                .collect(java.util.stream.Collectors.toList()));
        }
    }

    @CacheEvict(value = "subscription-plans", allEntries = true)
    @Transactional
    public void delete(UUID id) {
        planRepository.deleteById(id);
    }
}
