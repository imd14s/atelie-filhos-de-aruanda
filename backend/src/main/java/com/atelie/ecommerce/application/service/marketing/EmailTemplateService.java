package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailTemplateRepository;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final JpaEmailTemplateRepository templateRepository;

    public List<EmailTemplate> getAllTemplates() {
        return templateRepository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    public EmailTemplate getTemplateById(UUID id) {
        return templateRepository.findById(id)
                .map(this::toDomain)
                .orElseThrow(() -> new NoSuchElementException("Template não encontrado."));
    }

    public EmailTemplate getBySlug(String slug) {
        return templateRepository.findBySlug(slug)
                .map(this::toDomain)
                .orElseThrow(() -> new NoSuchElementException("Template não encontrado."));
    }

    public EmailTemplate getByAutomationType(AutomationType type) {
        return templateRepository.findByAutomationTypeAndIsActiveTrue(type)
                .map(this::toDomain)
                .orElse(null);
    }

    @Transactional
    public EmailTemplate saveTemplate(EmailTemplate template) {
        EmailTemplateEntity entity = toEntity(template);
        return toDomain(templateRepository.save(entity));
    }

    @Transactional
    public void deleteTemplate(UUID id) {
        templateRepository.deleteById(id);
    }

    public EmailTemplate toDomain(EmailTemplateEntity entity) {
        if (entity == null) return null;
        return EmailTemplate.builder()
                .id(entity.getId())
                .slug(entity.getSlug())
                .name(entity.getName())
                .subject(entity.getSubject())
                .content(entity.getContent())
                .signatureId(entity.getSignatureId())
                .automationType(entity.getAutomationType())
                .automationDescription(entity.getAutomationDescription())
                .isActive(entity.isActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public EmailTemplateEntity toEntity(EmailTemplate domain) {
        if (domain == null) return null;
        return EmailTemplateEntity.builder()
                .id(domain.getId())
                .slug(domain.getSlug())
                .name(domain.getName())
                .subject(domain.getSubject())
                .content(domain.getContent())
                .signatureId(domain.getSignatureId())
                .automationType(domain.getAutomationType())
                .automationDescription(domain.getAutomationDescription())
                .isActive(domain.isActive())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }
}
