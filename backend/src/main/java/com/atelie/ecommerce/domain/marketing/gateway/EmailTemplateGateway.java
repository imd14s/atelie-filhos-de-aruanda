package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EmailTemplateGateway {
    List<EmailTemplate> findAll();
    Page<EmailTemplate> findAll(Pageable pageable);
    Optional<EmailTemplate> findById(UUID id);
    Optional<EmailTemplate> findByAutomationTypeAndIsActiveTrue(AutomationType automationType);
    EmailTemplate save(EmailTemplate emailTemplate);
    void deleteById(UUID id);
    boolean existsById(UUID id);
    void deleteAll();
}
