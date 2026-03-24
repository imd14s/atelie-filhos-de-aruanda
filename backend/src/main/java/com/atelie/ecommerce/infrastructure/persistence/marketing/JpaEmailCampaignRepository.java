package com.atelie.ecommerce.infrastructure.persistence.marketing;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailCampaignEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface JpaEmailCampaignRepository extends JpaRepository<EmailCampaignEntity, UUID> {
    List<EmailCampaignEntity> findByStatus(EmailCampaign.CampaignStatus status);
}
