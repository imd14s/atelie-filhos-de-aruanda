package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.marketing.gateway.EmailTemplateGateway;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.EmailTemplatePersistenceMapper;

@Component
@RequiredArgsConstructor
public class EmailTemplatePersistenceGateway implements EmailTemplateGateway {

	private final JpaEmailTemplateRepository repository;
	private final EmailTemplatePersistenceMapper mapper;

	@Override
	public List<EmailTemplate> findAll() {
		return repository.findAll().stream().map(mapper::toDomain).collect(Collectors.toList());
	}

	@Override
	public Page<EmailTemplate> findAll(Pageable pageable) {
		return repository.findAll(pageable).map(mapper::toDomain);
	}

	@Override
	public Optional<EmailTemplate> findById(UUID templateId) {
		return repository.findById(templateId).map(mapper::toDomain);
	}

	@Override
	public Optional<EmailTemplate> findByAutomationTypeAndActiveIsTrue(AutomationType automationType) {
		return repository.findByAutomationTypeAndActiveIsTrue(automationType).map(mapper::toDomain);
	}

    @Override
    public EmailTemplate save(EmailTemplate emailTemplate) {
        EmailTemplateEntity entity = mapper.toEntity(emailTemplate);
        if (emailTemplate.getId() != null) {
            repository.findById(emailTemplate.getId()).ifPresent(existing -> {
                entity.setSlug(existing.getSlug());
                entity.setCreatedAt(existing.getCreatedAt());
            });
        }
        return mapper.toDomain(repository.save(entity));
    }

	@Override
	public void deleteById(UUID templateId) {
		repository.deleteById(templateId);
	}

	@Override
	public boolean existsById(UUID templateId) {
		return repository.existsById(templateId);
	}

	@Override
	public void deleteAll() {
		repository.deleteAll();
	}
}
