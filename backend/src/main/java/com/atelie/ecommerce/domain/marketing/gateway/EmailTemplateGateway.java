package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;

public interface EmailTemplateGateway {
	List<EmailTemplate> findAll();

	Page<EmailTemplate> findAll(Pageable pageable);

Optional<EmailTemplate> findById(UUID identifier);

Optional<EmailTemplate> findByAutomationTypeAndActiveIsTrue(AutomationType automationType);

EmailTemplate saveEntity(EmailTemplate emailTemplate);

void deleteById(UUID identifier);

boolean existsById(UUID identifier);

	void deleteAll();
}
