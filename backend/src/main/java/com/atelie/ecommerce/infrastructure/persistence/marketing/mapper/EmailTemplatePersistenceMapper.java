package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailTemplateEntity;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface EmailTemplatePersistenceMapper {
	@Mapping(source = "entityId", target = "templateId")
    EmailTemplate toDomain(EmailTemplateEntity entity);

	@Mapping(source = "templateId", target = "entityId")
    EmailTemplateEntity toEntity(EmailTemplate domain);
}
