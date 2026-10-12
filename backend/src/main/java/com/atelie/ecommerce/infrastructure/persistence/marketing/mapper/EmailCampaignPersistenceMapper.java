package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailCampaignEntity;

@Mapper(componentModel = "spring")
public interface EmailCampaignPersistenceMapper {
	// "title" e apelido de "name" (setTitle grava this.name) - "name" ja e mapeado.
	@Mapping(target = "title", ignore = true)
	@Mapping(source = "entityId", target = "id")
    EmailCampaign toDomain(EmailCampaignEntity entity);

	@Mapping(source = "id", target = "entityId")
    EmailCampaignEntity toEntity(EmailCampaign domain);
}
