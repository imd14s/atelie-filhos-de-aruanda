package com.atelie.ecommerce.infrastructure.persistence.marketing.mapper;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailCampaignEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface EmailCampaignPersistenceMapper {
    EmailCampaign toDomain(EmailCampaignEntity entity);
    EmailCampaignEntity toEntity(EmailCampaign domain);
}
