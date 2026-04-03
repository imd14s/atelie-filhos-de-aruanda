package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface EmailTemplatePersistenceMapper {
    EmailTemplate toDomain(EmailTemplateEntity entity);
    EmailTemplateEntity toEntity(EmailTemplate domain);
}
