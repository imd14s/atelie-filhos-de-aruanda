package com.atelie.ecommerce.application.service.marketing;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.domain.marketing.gateway.EmailTemplateGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final EmailTemplateGateway templateGateway;
    private final com.atelie.ecommerce.domain.media.MediaCleanupRegistrar mediaCleanupRegistrar;

    public List<EmailTemplate> getAllTemplates() {
        return templateGateway.findAll();
    }

    public Page<EmailTemplate> getAllTemplates(Pageable pageable) {
        return templateGateway.findAll(pageable);
    }

    public EmailTemplate getTemplateById(UUID templateId) {
        return templateGateway.findById(templateId)
                .orElseThrow(() -> new NoSuchElementException("Template não encontrado."));
    }

    public EmailTemplate getByAutomationType(AutomationType type) {
        return templateGateway.findByAutomationTypeAndActiveIsTrue(type).orElse(null);
    }

    @Transactional
    public EmailTemplate saveTemplate(EmailTemplate template) {
        return templateGateway.save(template);
    }

    @Transactional
    public EmailTemplate updateTemplate(UUID templateId, EmailTemplate partialUpdate) {
        EmailTemplate existing = getTemplateById(templateId);

        if (partialUpdate.getName() != null) {
            existing.setName(partialUpdate.getName());
        }
        if (partialUpdate.getSubject() != null) {
            existing.setSubject(partialUpdate.getSubject());
        }
        if (partialUpdate.getContent() != null) {
            existing.setContent(partialUpdate.getContent());
        }
        existing.setSignatureId(partialUpdate.getSignatureId());
        existing.setAutomationDescription(partialUpdate.getAutomationDescription());
        existing.setActive(partialUpdate.isActive());

        return templateGateway.save(existing);
    }

    @Transactional
    public void deleteTemplate(UUID templateId) {
        EmailTemplate template = templateGateway.findById(templateId).orElse(null);
        java.util.Set<String> mediaUrls = template == null
                ? java.util.Collections.emptySet()
                : com.atelie.ecommerce.domain.media.RichTextMediaCollector.collect(template.getContent());

        templateGateway.deleteById(templateId);

        mediaCleanupRegistrar.scheduleCleanup(mediaUrls);
    }
}
