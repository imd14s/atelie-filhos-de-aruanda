package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailCampaignEntity;

@Mapper(componentModel = "spring")
public interface EmailCampaignPersistenceMapper {
	@Mapping(source = "entityId", target = "campaignId")
    EmailCampaign toDomain(EmailCampaignEntity entity);

	@Mapping(source = "campaignId", target = "entityId")
    EmailCampaignEntity toEntity(EmailCampaign domain);
}
