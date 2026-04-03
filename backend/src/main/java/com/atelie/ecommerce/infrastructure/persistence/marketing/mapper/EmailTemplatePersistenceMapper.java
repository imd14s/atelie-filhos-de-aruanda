package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface EmailTemplatePersistenceMapper {
    EmailTemplate toDomain(EmailTemplateEntity entity);
    EmailTemplateEntity toEntity(EmailTemplate domain);
}
