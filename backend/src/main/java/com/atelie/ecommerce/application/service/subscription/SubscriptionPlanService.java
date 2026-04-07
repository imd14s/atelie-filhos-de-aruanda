package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionPlanGateway;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.application.service.subscription.SubscriptionPriceCalculator.PriceBreakdown;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanTemplateEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionPlanService {

private final SubscriptionPlanGateway planGateway;
private final MediaGateway mediaGateway;
private final SubscriptionPriceCalculator priceCalculator;
private final JpaSubscriptionPlanTemplateRepository templateRepository;
private final com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanRepository planRepository;

    @Transactional(readOnly = true)
    public List<SubscriptionPlan> listAll() {
        return planGateway.findAll();
    }

    @Cacheable("subscription-plans")
    @Transactional(readOnly = true)
    public List<SubscriptionPlan> listActive() {
        return planGateway.findActive();
    }

    @Transactional(readOnly = true)
    public SubscriptionPlan getById(UUID id) {
        return planGateway.findById(id)
                .orElseThrow(() -> new NotFoundException("Plano não encontrado"));
    }

    @CacheEvict(value = "subscription-plans", allEntries = true)
    @Transactional
    public SubscriptionPlan save(SubscriptionPlan domain, MultipartFile image) {
        
        if (domain.getId() == null) {
            domain.setId(UUID.randomUUID());
        }

        if (image != null && !image.isEmpty()) {
            try {
                var mediaAsset = mediaGateway.upload(image.getBytes(), image.getOriginalFilename(), image.getContentType(), true);
                domain.setImageUrl("/api/media/public/" + mediaAsset.getId());
            } catch (Exception e) {
                throw new MediaStorageException("Falha ao salvar imagem do plano: " + e.getMessage());
            }
        }

        // Garante integridade das relações no domínio se necessário
        if (domain.getFrequencyRules() != null) {
             domain.getFrequencyRules().forEach(rule -> {
                 if (rule.getId() == null) rule.setId(UUID.randomUUID());
             });
        }

        return planGateway.save(domain);
    }

    @CacheEvict(value = "subscription-plans", allEntries = true)
    @Transactional
    public void delete(UUID id) {
        planGateway.deleteById(id);
    }

@Transactional(readOnly = true)
public PriceBreakdown calculatePrice(UUID planId, String frequency,
        List<SubscriptionPlan.SubscriptionPlanProduct> selectedProducts,
        BigDecimal shippingCost, Boolean includeShippingInTotal) {
    SubscriptionPlan plan = getById(planId);
    return priceCalculator.getPriceBreakdown(plan, frequency, selectedProducts, shippingCost, includeShippingInTotal);
}

@Transactional
public SubscriptionPlanTemplateEntity createTemplate(UUID planId, SubscriptionPlanTemplateEntity template) {
    SubscriptionPlan plan = getById(planId);
    var planEntity = planRepository.findById(planId).orElseThrow();
    template.setPlan(planEntity);
    return templateRepository.save(template);
}

@Transactional(readOnly = true)
public List<SubscriptionPlanTemplateEntity> getTemplatesByPlanId(UUID planId) {
    return templateRepository.findByPlanIdAndActiveTrue(planId);
}

@Transactional(readOnly = true)
public SubscriptionPlanTemplateEntity getTemplateById(UUID id) {
    return templateRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Template não encontrado"));
}

@Transactional
public SubscriptionPlanTemplateEntity updateTemplate(UUID id, SubscriptionPlanTemplateEntity template) {
    SubscriptionPlanTemplateEntity existing = getTemplateById(id);
    if (template.getMinProducts() != null) {
        existing.setMinProducts(template.getMinProducts());
    }
    if (template.getMaxProducts() != null) {
        existing.setMaxProducts(template.getMaxProducts());
    }
    if (template.getBasePrice() != null) {
        existing.setBasePrice(template.getBasePrice());
    }
    if (template.getAvailableFrequencies() != null) {
        existing.setAvailableFrequencies(template.getAvailableFrequencies());
    }
    if (template.getPreSelectedProductIds() != null) {
        existing.setPreSelectedProductIds(template.getPreSelectedProductIds());
    }
    if (template.getAllowCustomization() != null) {
        existing.setAllowCustomization(template.getAllowCustomization());
    }
    if (template.getRequireApproval() != null) {
        existing.setRequireApproval(template.getRequireApproval());
    }
    if (template.getDescription() != null) {
        existing.setDescription(template.getDescription());
    }
    if (template.getActive() != null) {
        existing.setActive(template.getActive());
    }
    return templateRepository.save(existing);
}

@Transactional
public void deleteTemplate(UUID id) {
    SubscriptionPlanTemplateEntity template = getTemplateById(id);
    templateRepository.delete(template);
}
}
