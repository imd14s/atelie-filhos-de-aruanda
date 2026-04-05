package com.atelie.ecommerce.application.service.subscription;

import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.domain.exception.MediaStorageException;
import com.atelie.ecommerce.domain.exception.BusinessException;
import com.atelie.ecommerce.domain.media.MediaGateway;
import com.atelie.ecommerce.domain.subscription.gateway.SubscriptionPlanGateway;
import com.atelie.ecommerce.domain.subscription.model.SubscriptionPlan;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SubscriptionPlanService {

    private final SubscriptionPlanGateway planGateway;
    private final MediaGateway mediaGateway;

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
}
