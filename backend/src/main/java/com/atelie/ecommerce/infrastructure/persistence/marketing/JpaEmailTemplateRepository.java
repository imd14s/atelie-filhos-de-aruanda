package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaEmailTemplateRepository extends JpaRepository<EmailTemplateEntity, UUID> {
    Optional<EmailTemplateEntity> findBySlug(String slug);

    Optional<EmailTemplateEntity> findByAutomationTypeAndIsActiveTrue(AutomationType automationType);
}
