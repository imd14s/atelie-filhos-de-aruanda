package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.gateway.EmailTemplateGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.EmailTemplatePersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Component
@RequiredArgsConstructor
public class EmailTemplatePersistenceGateway implements EmailTemplateGateway {

    private final JpaEmailTemplateRepository repository;
    private final EmailTemplatePersistenceMapper mapper;

    @Override
    public List<EmailTemplate> findAll() {
        return repository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Page<EmailTemplate> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(mapper::toDomain);
    }

    @Override
    public Optional<EmailTemplate> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<EmailTemplate> findByAutomationTypeAndIsActiveTrue(AutomationType automationType) {
        return repository.findByAutomationTypeAndIsActiveTrue(automationType).map(mapper::toDomain);
    }

    @Override
    public EmailTemplate save(EmailTemplate emailTemplate) {
        EmailTemplateEntity entity = mapper.toEntity(emailTemplate);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public boolean existsById(UUID id) {
        return repository.existsById(id);
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }
}
