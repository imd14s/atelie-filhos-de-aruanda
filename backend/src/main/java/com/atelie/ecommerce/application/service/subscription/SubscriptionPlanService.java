package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.api.common.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanProductEntity;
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
    public List<SubscriptionPlanEntity> listAll() {
        List<SubscriptionPlanEntity> plans = planRepository.findAll();
        plans.forEach(this::initializePlan);
        return plans;
    }

    @Cacheable("subscription-plans")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public List<SubscriptionPlanEntity> listActive() {
        List<SubscriptionPlanEntity> plans = planRepository.findByActiveTrue();
        plans.forEach(this::initializePlan);
        return plans;
    }

    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public SubscriptionPlanEntity getById(UUID id) {
        SubscriptionPlanEntity plan = planRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Plano não encontrado"));
        initializePlan(plan);
        return plan;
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
    public SubscriptionPlanEntity save(SubscriptionPlanEntity plan,
            org.springframework.web.multipart.MultipartFile image) {
        if (plan.getId() == null) {
            plan.setId(UUID.randomUUID());
        }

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

        return planRepository.save(plan);
    }

    @CacheEvict(value = "subscription-plans", allEntries = true)
    @Transactional
    public void delete(UUID id) {
        planRepository.deleteById(id);
    }
}
