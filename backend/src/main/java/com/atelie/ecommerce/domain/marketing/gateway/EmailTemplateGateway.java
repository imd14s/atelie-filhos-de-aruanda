package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmailTemplateGateway {
    List<EmailTemplate> findAll();
    Optional<EmailTemplate> findById(UUID id);
    Optional<EmailTemplate> findByAutomationTypeAndIsActiveTrue(AutomationType automationType);
    EmailTemplate save(EmailTemplate emailTemplate);
    void deleteById(UUID id);
    boolean existsById(UUID id);
    void deleteAll();
}
