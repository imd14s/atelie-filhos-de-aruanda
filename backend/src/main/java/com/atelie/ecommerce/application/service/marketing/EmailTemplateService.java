package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.EmailTemplateGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final EmailTemplateGateway templateGateway;

    public List<EmailTemplate> getAllTemplates() {
        return templateGateway.findAll();
    }

    public Page<EmailTemplate> getAllTemplates(Pageable pageable) {
        return templateGateway.findAll(pageable);
    }

    public EmailTemplate getTemplateById(UUID id) {
        return templateGateway.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Template não encontrado."));
    }

    public EmailTemplate getByAutomationType(AutomationType type) {
        return templateGateway.findByAutomationTypeAndIsActiveTrue(type)
                .orElse(null);
    }

    @Transactional
    public EmailTemplate saveTemplate(EmailTemplate template) {
        return templateGateway.save(template);
    }

    @Transactional
    public void deleteTemplate(UUID id) {
        templateGateway.deleteById(id);
    }
}
