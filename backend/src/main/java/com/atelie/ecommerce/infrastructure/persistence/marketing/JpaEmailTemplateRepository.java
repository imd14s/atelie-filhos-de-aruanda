package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;

@Repository
public interface JpaEmailTemplateRepository extends JpaRepository<EmailTemplateEntity, UUID> {
	Optional<EmailTemplateEntity> findByAutomationTypeAndActiveIsTrue(AutomationType automationType);
}
