package com.atelie.ecommerce.application.service.subscription;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.atelie.ecommerce.application.service.subscription.SubscriptionPriceCalculator.PriceBreakdown;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.media.MediaCleanupRegistrar;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionPlanGateway;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import com.atelie.ecommerce.infrastructure.persistence.subscription.entity.SubscriptionPlanTemplateEntity;
import com.atelie.ecommerce.infrastructure.persistence.subscription.repository.JpaSubscriptionPlanTemplateRepository;

@Service
@RequiredArgsConstructor
public class SubscriptionPlanService {

	private final SubscriptionPlanGateway planGateway;
	private final MediaGateway mediaGateway;
	private final MediaCleanupRegistrar mediaCleanupRegistrar;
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
	public SubscriptionPlan getById(UUID planId) {
		return planGateway.findById(planId).orElseThrow(() -> new NotFoundException("Plano não encontrado"));
	}

	@CacheEvict(value = "subscription-plans", allEntries = true)
	@Transactional
	public SubscriptionPlan savePlan(SubscriptionPlan domain, MultipartFile image) {

		String oldImageUrl = null;
		if (domain.getId() == null) {
			domain.setId(UUID.randomUUID());
		} else {
			oldImageUrl = planGateway.findById(domain.getId()).map(SubscriptionPlan::getImageUrl).orElse(null);
		}

		if (image != null && !image.isEmpty()) {
			try {
				var mediaAsset = mediaGateway.upload(image.getBytes(), image.getOriginalFilename(),
						image.getContentType(), true);
				domain.setImageUrl("/api/media/public/" + mediaAsset.getAssetId());
        } catch (Exception exception) {
            throw new MediaStorageException("Falha ao salvar imagem do plano: " + exception.getMessage());
        }
		}

		// Garante integridade das relações no domínio se necessário
		if (domain.getFrequencyRules() != null) {
			domain.getFrequencyRules().forEach(rule -> {
				if (rule.getId() == null)
					rule.setId(UUID.randomUUID());
			});
		}

		SubscriptionPlan saved = planGateway.save(domain);

		if (image != null && !image.isEmpty() && oldImageUrl != null && !oldImageUrl.isBlank()
				&& !oldImageUrl.equals(saved.getImageUrl())) {
			mediaCleanupRegistrar.scheduleCleanup(java.util.Set.of(oldImageUrl));
		}

		return saved;
	}

	@CacheEvict(value = "subscription-plans", allEntries = true)
	@Transactional
	public void delete(UUID planId) {
		SubscriptionPlan plan = planGateway.findById(planId)
				.orElseThrow(() -> new NotFoundException("Plano não encontrado"));

		java.util.Set<String> mediaUrls = new java.util.HashSet<>();
		if (plan.getImageUrl() != null && !plan.getImageUrl().isBlank()) {
			mediaUrls.add(plan.getImageUrl());
		}

		planGateway.deleteById(planId);

		mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
	}

	@Transactional(readOnly = true)
	public PriceBreakdown calculatePrice(UUID planId, String frequency,
			List<SubscriptionPlan.SubscriptionPlanProduct> selectedProducts, BigDecimal shippingCost,
			Boolean includeShippingInTotal) {
		SubscriptionPlan plan = getById(planId);
		return priceCalculator.getPriceBreakdown(plan, frequency, selectedProducts, shippingCost,
				includeShippingInTotal);
	}

	@Transactional
	public SubscriptionPlanTemplateEntity createTemplate(UUID planId, SubscriptionPlanTemplateEntity template) {
		var planEntity = planRepository.findById(planId).orElseThrow();
		template.setPlan(planEntity);
		return templateRepository.save(template);
	}

	@Transactional(readOnly = true)
	public List<SubscriptionPlanTemplateEntity> getTemplatesByPlanId(UUID planId) {
		return templateRepository.findByPlanIdAndActiveTrue(planId);
	}

	@Transactional(readOnly = true)
	public SubscriptionPlanTemplateEntity getTemplateById(UUID templateId) {
		return templateRepository.findById(templateId)
				.orElseThrow(() -> new NotFoundException("Template não encontrado"));
	}

	@Transactional
	public SubscriptionPlanTemplateEntity updateTemplate(UUID templateId, SubscriptionPlanTemplateEntity template) {
		SubscriptionPlanTemplateEntity existing = getTemplateById(templateId);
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
	public void deleteTemplate(UUID templateId) {
		SubscriptionPlanTemplateEntity template = getTemplateById(templateId);
		templateRepository.delete(template);
	}
}
